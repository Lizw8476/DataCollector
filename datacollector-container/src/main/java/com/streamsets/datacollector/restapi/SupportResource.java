package com.streamsets.datacollector.restapi;

import com.google.common.io.ByteStreams;
import com.streamsets.datacollector.bundles.content.BundleGeneratorUtils;
import com.streamsets.datacollector.store.PipelineStoreException;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.lang.management.ThreadInfo;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.annotation.security.DenyAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.StreamingOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/v1/system")
@Api("StreamSets Support Useful Endpoints")
@DenyAll
@RequiresCredentialsDeployed
public class SupportResource {
   private static final Logger LOG = LoggerFactory.getLogger(SupportResource.class);
   private final ExecutorService executor;

   @Inject
   public SupportResource() {
      // We intentional limit this to a single threaded executor
      this.executor = Executors.newSingleThreadExecutor();
   }

   @POST
   @Path("/gc")
   @ApiOperation(
      value = "Run System.gc()",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response gc() throws PipelineStoreException {
      LOG.info("Requested System.gc() call");
      System.gc();
      return Response.ok().build();
   }

   @GET
   @Path("/threads/dumps")
   @ApiOperation(
      value = "Generates thread dumps in zip files waiting N milliseconds between each thread dump.",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/octet-stream"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response threadDumps(@QueryParam("count") @DefaultValue("2") int count, @QueryParam("waitMillis") @DefaultValue("1000") long waitMillis) throws IOException {
      final PipedInputStream inputStream = new PipedInputStream();
      PipedOutputStream outputStream = new PipedOutputStream();
      inputStream.connect(outputStream);
      ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream);
      this.executor.submit(() -> {
         try {
            for(int iteration = 0; iteration < count; ++iteration) {
               if (iteration != 0) {
                  Thread.sleep(waitMillis);
               }

               zipOutputStream.putNextEntry(new ZipEntry("threads_" + LocalDateTime.now().toString().replace(":", "_") + ".txt"));
               ThreadInfo[] threads = BundleGeneratorUtils.getThreadInfos();
               zipOutputStream.write(BundleGeneratorUtils.threadInfosToString(threads).getBytes(StandardCharsets.UTF_8));
               zipOutputStream.closeEntry();
               zipOutputStream.flush();
            }

            zipOutputStream.close();
         } catch (Exception var6) {
            LOG.error("Can't generate thread dumps", var6);
         }

      });
      StreamingOutput streamingOutput = new StreamingOutput() {
         public void write(OutputStream outputStream) throws IOException, WebApplicationException {
            ByteStreams.copy(inputStream, outputStream);
         }
      };
      return Response.ok().header("content-disposition", "attachment; filename=\"thread_dumps_" + LocalDateTime.now() + ".zip\"").entity(streamingOutput).build();
   }
}
