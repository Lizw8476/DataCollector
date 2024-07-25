package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.restapi.rbean.lang.ErrorMsg;
import com.streamsets.datacollector.restapi.rbean.rest.ErrorRestResponse;
import com.streamsets.datacollector.restapi.rbean.rest.RestResource;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.ErrorCodeException;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Provider
public class ExceptionToHttpErrorProvider implements ExceptionMapper<Exception> {
   private static Logger LOG = LoggerFactory.getLogger(ExceptionToHttpErrorProvider.class);
   private static final String ERROR_JSON = "RemoteException";
   private static final String ERROR_CODE_JSON = "errorCode";
   private static final String ERROR_EXCEPTION_JSON = "exception";
   private static final String ERROR_CLASSNAME_JSON = "javaClassName";
   private static final String ERROR_MESSAGE_JSON = "message";
   private static final String ERROR_LOCALIZED_MESSAGE_JSON = "localizedMessage";
   private static final String ERROR_STACK_TRACE = "stackTrace";
   private static final String ERROR_ANTENNA_DOCTOR_JSON = "antennaDoctorMessages";
   private static final String ENTER = System.getProperty("line.separator");

   protected Response createResponse(Response.Status status, Throwable ex) {
      Map json = new LinkedHashMap();
      json.put("message", this.getOneLineMessage(ex, false));
      if (ex instanceof StageException) {
         json.put("errorCode", ((StageException)ex).getErrorCode().getCode());
      } else if (ex instanceof ErrorCodeException) {
         json.put("errorCode", ((ErrorCodeException)ex).getErrorCode().getCode());
      } else if (ex instanceof RuntimeException) {
         json.put("errorCode", ContainerError.CONTAINER_0000.getCode());
      }

      json.put("localizedMessage", this.getOneLineMessage(ex, true));
      json.put("exception", ex.getClass().getSimpleName());
      json.put("javaClassName", ex.getClass().getName());
      json.put("antennaDoctorMessages", this.runAntennaDoctorIfNeeded(ex));
      StringWriter writer = new StringWriter();
      PrintWriter printWriter = new PrintWriter(writer);
      ex.printStackTrace(printWriter);
      printWriter.close();
      json.put("stackTrace", writer.toString());
      Map response = new LinkedHashMap();
      response.put("RemoteException", json);
      return Response.status(status).type("application/json").entity(response).build();
   }

   protected String getOneLineMessage(Throwable exception, boolean localized) {
      String message = localized ? exception.getLocalizedMessage() : exception.toString();
      if (message != null) {
         int i = message.indexOf(ENTER);
         if (i > -1) {
            message = message.substring(0, i);
         }
      }

      return message;
   }

   public Response toResponse(Exception ex) {
      if (RestResource.isRestResource()) {
         return this.handleRestResourceException(ex);
      } else if (ex instanceof WebApplicationException) {
         return ((WebApplicationException)ex).getResponse();
      } else {
         LOG.error("REST API call error: {}", ex.toString(), ex);
         return this.createResponse(Status.INTERNAL_SERVER_ERROR, ex);
      }
   }

   private Response handleRestResourceException(Exception ex) {
      ErrorRestResponse restResponse = new ErrorRestResponse();
      int status = Status.INTERNAL_SERVER_ERROR.getStatusCode();
      if (ex instanceof WebApplicationException) {
         status = ((WebApplicationException)ex).getResponse().getStatus();
      } else if (ex instanceof NullPointerException) {
         status = Status.BAD_REQUEST.getStatusCode();
         restResponse.addMessage(new ErrorMsg(ExceptionToHttpErrorProvider.Errors.REST_001, new Object[]{ex.getMessage()}));
      } else if (ex instanceof IllegalArgumentException) {
         status = Status.BAD_REQUEST.getStatusCode();
         restResponse.addMessage(new ErrorMsg(ExceptionToHttpErrorProvider.Errors.REST_001, new Object[]{ex.getMessage()}));
      } else if (ex instanceof RuntimeException) {
         status = Status.INTERNAL_SERVER_ERROR.getStatusCode();
         restResponse.addMessage(new ErrorMsg(ExceptionToHttpErrorProvider.Errors.REST_000, new Object[]{ex.getMessage()}));
      }

      LOG.error("REST error, URL '{}' httpStatus '{}' : {}", new Object[]{"", status, ex.toString(), ex});
      restResponse.setHttpStatusCode(status);
      return Response.status(status).type("application/json").entity(restResponse).build();
   }

   private List runAntennaDoctorIfNeeded(Throwable ex) {
      if (!(ex instanceof Exception)) {
         return Collections.emptyList();
      } else if (AntennaDoctor.getInstance() == null) {
         return Collections.emptyList();
      } else if (ex instanceof StageException) {
         StageException e = (StageException)ex;
         return e.getAntennaDoctorMessages() != null ? e.getAntennaDoctorMessages() : AntennaDoctor.getInstance().onRest(e.getErrorCode(), e.getParams());
      } else if (ex instanceof ErrorCodeException) {
         ErrorCodeException e = (ErrorCodeException)ex;
         return AntennaDoctor.getInstance().onRest(e.getErrorCode(), e.getParams());
      } else {
         return AntennaDoctor.getInstance().onRest((Exception)ex);
      }
   }

   static enum Errors implements ErrorCode {
      REST_000("Internal Error: {}"),
      REST_001("Bad Request: {}");

      private String message;

      private Errors(String message) {
         this.message = message;
      }

      public String getCode() {
         return this.name();
      }

      public String getMessage() {
         return this.message;
      }

      // $FF: synthetic method
      private static Errors[] $values() {
         return new Errors[]{REST_000, REST_001};
      }
   }
}
