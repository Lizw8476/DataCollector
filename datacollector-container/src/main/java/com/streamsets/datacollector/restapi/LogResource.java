package com.streamsets.datacollector.restapi;

import com.google.common.io.Resources;
import com.streamsets.datacollector.event.client.impl.MovedDpmJerseyClientFilter;
import com.streamsets.datacollector.log.LogUtils;
import com.streamsets.datacollector.log.ReverseGroupedLinesLogReader;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.store.impl.AclPipelineStoreTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.util.Grok;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.annotation.security.DenyAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.GenericType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.filter.CsrfProtectionFilter;

@Path("/v1/system")
@Api("system")
@DenyAll
@RequiresCredentialsDeployed
public class LogResource {
   private static final String X_SDC_LOG_PREVIOUS_OFFSET_HEADER = "X-SDC-LOG-PREVIOUS-OFFSET";
   private static final String EXCEPTION = "exception";
   private static long MAX_EXCEPTION_LENGTH = 10240L;
   private final RuntimeInfo runtimeInfo;
   private final PipelineStoreTask store;
   private final Configuration config;

   @Inject
   public LogResource(RuntimeInfo runtimeInfo, Principal principal, PipelineStoreTask store, AclStoreTask aclStore, UserGroupManager userGroupManager, Configuration config) {
      this.runtimeInfo = runtimeInfo;
      this.config = config;
      UserJson currentUser;
      if (runtimeInfo.isDPMEnabled()) {
         currentUser = new UserJson((SSOPrincipal)principal);
      } else {
         currentUser = userGroupManager.getUser(principal);
      }

      if (runtimeInfo.isAclEnabled()) {
         this.store = new AclPipelineStoreTask(store, aclStore, currentUser);
      } else {
         this.store = store;
      }

   }

   @GET
   @Path("/logs")
   @ApiOperation("Return latest log file contents")
   @Produces({"text/plain"})
   @RolesAllowed({"admin", "creator", "manager", "datacollector:admin", "datacollector:creator", "datacollector:manager"})
   public Response currentLog(@QueryParam("endingOffset") @DefaultValue("-1") long startOffset, @QueryParam("extraMessage") String extraMessage, @QueryParam("pipeline") String pipeline, @QueryParam("severity") String severity, @Context SecurityContext context, @Context HttpServletRequest request) throws IOException, DataParserException, PipelineException {
      if (!context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin") && this.runtimeInfo.isAclEnabled()) {
         Utils.checkNotNull(pipeline, "Pipeline name");
      }

      if (!StringUtils.isEmpty(pipeline)) {
         try {
            PipelineInfo pipelineInfo = this.store.getInfo(pipeline);
            pipeline = pipelineInfo.getTitle() + "/" + pipelineInfo.getPipelineId();
         } catch (PipelineException var20) {
            String[] strArr = pipeline.split("__");
            if (strArr.length < 3 || !this.runtimeInfo.isDPMEnabled()) {
               throw var20;
            }

            String pipelineTitle = this.isJobAccessibleFromControlHub(request, strArr[strArr.length - 2] + ":" + strArr[strArr.length - 1]);
            if (pipelineTitle == null) {
               throw var20;
            }

            pipeline = pipelineTitle + "/" + pipeline;
         }
      }

      File logFile = new File(LogUtils.getLogFile(this.runtimeInfo));
      List logData = new ArrayList();
      ReverseGroupedLinesLogReader reverseGroupedLinesLogReader = new ReverseGroupedLinesLogReader(logFile, startOffset, 70L);

      ReverseGroupedLinesLogReader.LogMessages logMessages;
      try {
         logMessages = reverseGroupedLinesLogReader.readMessages();
      } catch (Throwable var19) {
         try {
            reverseGroupedLinesLogReader.close();
         } catch (Throwable var17) {
            var19.addSuppressed(var17);
         }

         throw var19;
      }

      reverseGroupedLinesLogReader.close();
      this.fetchLogData(logMessages.messages, logData, pipeline, severity);
      long offset = logMessages.offset;
      if ((severity != null || pipeline != null) && (long)logData.size() < 70L) {
         while(offset != 0L && (long)logData.size() < 70L) {
            reverseGroupedLinesLogReader = new ReverseGroupedLinesLogReader(logFile, offset, 70L);

            try {
               logMessages = reverseGroupedLinesLogReader.readMessages();
            } catch (Throwable var18) {
               try {
                  reverseGroupedLinesLogReader.close();
               } catch (Throwable var16) {
                  var18.addSuppressed(var16);
               }

               throw var18;
            }

            reverseGroupedLinesLogReader.close();
            ArrayList tempLogData = new ArrayList();
            this.fetchLogData(logMessages.messages, tempLogData, pipeline, severity);
            tempLogData.addAll(logData);
            logData = tempLogData;
            offset = logMessages.offset;
         }
      }

      return Response.ok().type("application/json").entity(logData).header("X-SDC-LOG-PREVIOUS-OFFSET", offset).build();
   }

   @GET
   @Path("/logs/files")
   @ApiOperation(
      value = "Returns all available SDC Log files",
      response = Map.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response listLogFiles() throws IOException {
      File[] logFiles = LogUtils.getLogFiles(this.runtimeInfo);
      List list = new ArrayList();
      File[] var3 = logFiles;
      int var4 = logFiles.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         File file = var3[var5];
         Map map = new HashMap();
         map.put("file", file.getName());
         map.put("lastModified", file.lastModified());
         list.add(map);
      }

      return Response.ok(list).build();
   }

   @GET
   @Path("/logs/files/{logName}")
   @ApiOperation(
      value = "Returns SDC Log File Content",
      response = String.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"text/plain"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response getLogFile(@PathParam("logName") String logName, @QueryParam("attachment") @DefaultValue("false") Boolean attachment) throws IOException {
      File newLogFile = null;
      File[] var5 = LogUtils.getLogFiles(this.runtimeInfo);
      int var6 = var5.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         File file = var5[var7];
         if (file.getName().equals(logName)) {
            newLogFile = file;
            break;
         }
      }

      Response response;
      if (newLogFile != null) {
         FileInputStream logStream = new FileInputStream(newLogFile);
         if (attachment) {
            return Response.ok().header("Content-Disposition", "attachment; filename=" + logName).entity(logStream).build();
         }

         response = Response.ok(logStream).build();
      } else {
         response = Response.status(Status.NOT_FOUND).build();
      }

      return response;
   }

   private void fetchLogData(List messagesLines, List logData, String pipeline, String severity) throws IOException, DataParserException {
      Grok defaultLogFileGrok = LogUtils.getLogGrok(this.runtimeInfo, true);
      Grok logFileGrok = LogUtils.getLogGrok(this.runtimeInfo, false);
      boolean lastMessageFiltered = false;
      boolean changePattern = true;
      boolean usingDefault = false;
      long exceptionLength = 0L;
      Iterator var12 = messagesLines.iterator();

      while(true) {
         while(var12.hasNext()) {
            String messageLine = (String)var12.next();
            Map namedGroupToValuesMap = null;
            if (!StringUtils.isBlank(messageLine) && ReverseGroupedLinesLogReader.DATE_PATTERN.matcher(messageLine).find()) {
               namedGroupToValuesMap = logFileGrok.extractNamedGroups(messageLine);
               if (namedGroupToValuesMap == null && changePattern) {
                  if (usingDefault) {
                     logFileGrok = LogUtils.getLogGrok(this.runtimeInfo, false);
                     usingDefault = false;
                  } else {
                     logFileGrok = defaultLogFileGrok;
                     usingDefault = true;
                  }

                  namedGroupToValuesMap = logFileGrok.extractNamedGroups(messageLine);
                  changePattern = false;
               }
            }

            if (namedGroupToValuesMap != null) {
               if (severity != null && !severity.equals(namedGroupToValuesMap.get("severity"))) {
                  lastMessageFiltered = true;
                  continue;
               }

               if (pipeline != null && !pipeline.equals(namedGroupToValuesMap.get("s-entity"))) {
                  lastMessageFiltered = true;
                  continue;
               }

               lastMessageFiltered = false;
               logData.add(namedGroupToValuesMap);
            } else if (!lastMessageFiltered && !logData.isEmpty()) {
               Map lastLogData = (Map)logData.get(logData.size() - 1);
               if (lastLogData.containsKey("exception")) {
                  String exception = (String)lastLogData.get("exception");
                  if (exceptionLength <= MAX_EXCEPTION_LENGTH) {
                     exceptionLength += (long)messageLine.length();
                     String newException;
                     if (exceptionLength > MAX_EXCEPTION_LENGTH) {
                        if (!exception.endsWith("... Truncated ...\n")) {
                           newException = exception + "... Truncated ...\n";
                        } else {
                           newException = exception;
                        }
                     } else {
                        newException = exception + messageLine;
                     }

                     lastLogData.put("exception", newException);
                  }
               } else {
                  lastLogData.put("exception", messageLine);
                  exceptionLength = (long)messageLine.length();
               }
            }

            changePattern = true;
         }

         return;
      }
   }

   @GET
   @Path("/log/config")
   @Produces({"text/plain"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response getLogConfig(@QueryParam("default") @DefaultValue("false") boolean defaultConfig) throws IOException {
      String fileName = this.runtimeInfo.getLog4jPropertiesFileName();
      Object log4jProperties;
      if (defaultConfig) {
         log4jProperties = Resources.getResource(fileName + "-default").openStream();
      } else {
         File file = new File(this.runtimeInfo.getConfigDir(), fileName);
         log4jProperties = new FileInputStream(file);
      }

      return Response.ok(log4jProperties).build();
   }

   @POST
   @Path("/log/config")
   @Consumes({"text/plain"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response setLogConfig(InputStream payload) throws IOException {
      File file = new File(this.runtimeInfo.getConfigDir(), this.runtimeInfo.getLog4jPropertiesFileName());
      OutputStream os = new FileOutputStream(file);

      try {
         IOUtils.copy(payload, os);
         payload.close();
      } catch (Throwable var7) {
         try {
            os.close();
         } catch (Throwable var6) {
            var7.addSuppressed(var6);
         }

         throw var7;
      }

      os.close();
      return Response.ok().build();
   }

   private String isJobAccessibleFromControlHub(HttpServletRequest request, String jobId) {
      String controlHubPipelineName = null;
      if (this.runtimeInfo.isDPMEnabled()) {
         DpmClientInfo dpmClientInfo = (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
         SSOPrincipal ssoPrincipal = (SSOPrincipal)request.getUserPrincipal();
         String userAuthToken = ssoPrincipal.getTokenStr();
         Response response = null;

         try {
            ClientConfig clientConfig = new ClientConfig();
            clientConfig.register(new MovedDpmJerseyClientFilter(dpmClientInfo));
            clientConfig.register(new CsrfProtectionFilter("CSRF"));
            Client client = ClientBuilder.newClient(clientConfig);
            response = ((WebTarget)client.target(dpmClientInfo.getDpmBaseUrl() + "jobrunner/rest/v1/job/" + jobId).register(new CsrfProtectionFilter("CSRF"))).request().header("X-SS-User-Auth-Token", userAuthToken).header("X-Requested-By", true).get();
            if (response.getStatus() == Status.OK.getStatusCode()) {
               Map job = (Map)response.readEntity(new GenericType() {
               });
               if (job != null && job.containsKey("pipelineName")) {
                  controlHubPipelineName = (String)job.get("pipelineName");
               }
            }
         } finally {
            if (response != null) {
               response.close();
            }

         }
      }

      return controlHubPipelineName;
   }
}
