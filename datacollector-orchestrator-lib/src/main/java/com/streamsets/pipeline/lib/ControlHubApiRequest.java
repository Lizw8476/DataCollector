package com.streamsets.pipeline.lib;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.config.ControlHubConfig;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import javax.ws.rs.core.Response.Status.Family;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ControlHubApiRequest {
   public static final int MAX_UNAUTHORIZED_ERROR_RETRIES = 10;
   ControlHubConfig controlHubConfig;
   Stage.Context context;
   ControlHubApiRetryPolicy controlHubApiRetryPolicy;
   private static final Logger LOG = LoggerFactory.getLogger(ControlHubApiRequest.class);

   public ControlHubApiRequest(ControlHubConfig controlHubConfig, Stage.Context context) {
      this.controlHubConfig = controlHubConfig;
      this.context = context;
      this.controlHubApiRetryPolicy = new ControlHubApiRetryPolicy(controlHubConfig, context);
   }

   Response postRequest(String url, Map queryParams, Map requestParams) throws ControlHubApiException {
      try {
         return (Response)this.controlHubApiRetryPolicy.retry(() -> {
            Response response = null;

            try {
               WebTarget webTarget = this.addQueryParameters(url, queryParams);
               response = webTarget.request().post(Entity.json(requestParams));
               this.validateHttpResponse(response);
               return response;
            } catch (ControlHubApiException | ControlHubClientError | ControlHubServerError | ControlHubTimeoutError | ControlHubUnauthorizedError | ControlHubApiError var6) {
               throw var6;
            } catch (Exception var7) {
               throw new ControlHubCoreException(var7.getMessage(), var7);
            }
         });
      } catch (ControlHubCoreException var5) {
         throw new ControlHubApiException(Utils.format(ControlHubErrors.CONTROL_HUB_18.getMessage(), new Object[]{var5.getMessage()}), var5.getException());
      } catch (Exception var6) {
         throw new ControlHubApiException(var6.getMessage(), var6);
      }
   }

   Response postRequest(String url, Map requestParams) throws ControlHubApiException {
      try {
         return (Response)this.controlHubApiRetryPolicy.retry(() -> {
            Response response = null;

            try {
               response = this.controlHubConfig.getClientBuilder().build().target(url).request().post(Entity.json(requestParams));
               this.validateHttpResponse(response);
               return response;
            } catch (ControlHubApiException | ControlHubClientError | ControlHubServerError | ControlHubTimeoutError | ControlHubUnauthorizedError | ControlHubApiError var5) {
               throw var5;
            } catch (Exception var6) {
               throw new ControlHubCoreException(var6.getMessage(), var6);
            }
         });
      } catch (ControlHubCoreException var4) {
         throw new ControlHubApiException(Utils.format(ControlHubErrors.CONTROL_HUB_18.getMessage(), new Object[]{var4.getMessage()}), var4.getException());
      } catch (Exception var5) {
         throw new ControlHubApiException(var5.getMessage(), var5);
      }
   }

   Response postRequest(String url, List requestParams) throws ControlHubApiException {
      try {
         return (Response)this.controlHubApiRetryPolicy.retry(() -> {
            Response response = null;

            try {
               response = this.controlHubConfig.getClientBuilder().build().target(url).request().post(Entity.json(requestParams));
               this.validateHttpResponse(response);
               return response;
            } catch (ControlHubApiException | ControlHubClientError | ControlHubServerError | ControlHubTimeoutError | ControlHubUnauthorizedError | ControlHubApiError var5) {
               throw var5;
            } catch (Exception var6) {
               throw new ControlHubCoreException(var6.getMessage(), var6);
            }
         });
      } catch (ControlHubCoreException var4) {
         throw new ControlHubApiException(Utils.format(ControlHubErrors.CONTROL_HUB_18.getMessage(), new Object[]{var4.getMessage()}), var4.getException());
      } catch (Exception var5) {
         throw new ControlHubApiException(var5.getMessage(), var5);
      }
   }

   Response getRequest(String jobMetricsUrl, Map requestParams) throws ControlHubApiException {
      try {
         return (Response)this.controlHubApiRetryPolicy.retry(() -> {
            Response response = null;

            try {
               WebTarget target = this.buildTarget(jobMetricsUrl, requestParams);
               response = target.request().get();
               this.validateHttpResponse(response);
               return response;
            } catch (ControlHubApiException | ControlHubClientError | ControlHubServerError | ControlHubTimeoutError | ControlHubUnauthorizedError | ControlHubApiError var5) {
               throw var5;
            } catch (Exception var6) {
               throw new ControlHubCoreException(var6.getMessage(), var6);
            }
         });
      } catch (ControlHubCoreException var4) {
         throw new ControlHubApiException(Utils.format(ControlHubErrors.CONTROL_HUB_18.getMessage(), new Object[]{var4.getMessage()}), var4.getException());
      } catch (Exception var5) {
         throw new ControlHubApiException(var5.getMessage(), var5);
      }
   }

   @VisibleForTesting
   public WebTarget buildTarget(String jobMetricsUrl, Map requestParams) {
      WebTarget target = this.controlHubConfig.getClientBuilder().build().target(jobMetricsUrl);

      Map.Entry parameter;
      for(Iterator var4 = requestParams.entrySet().iterator(); var4.hasNext(); target = target.queryParam((String)parameter.getKey(), new Object[]{parameter.getValue()})) {
         parameter = (Map.Entry)var4.next();
      }

      return target;
   }

   private void validateHttpResponse(Response response) throws ControlHubApiException, ControlHubApiError, ControlHubClientError, ControlHubServerError, ControlHubTimeoutError, ControlHubUnauthorizedError {
      if (response == null) {
         throw new ControlHubApiException(ControlHubErrors.CONTROL_HUB_01.getMessage(), new NullPointerException(ControlHubErrors.CONTROL_HUB_01.getMessage()));
      } else {
         Response.Status status = Status.fromStatusCode(response.getStatus());
         Response.Status.Family statusFamily = response.getStatusInfo().getFamily();
         String message = "";
         if (Family.SUCCESSFUL != statusFamily && response.hasEntity()) {
            try {
               message = (String)response.readEntity(String.class);
            } catch (Exception var6) {
               message = "Unexpected error";
            }
         }

         switch (statusFamily) {
            case SUCCESSFUL:
               return;
            case SERVER_ERROR:
               throw new ControlHubServerError(status, Utils.format(ControlHubErrors.CONTROL_HUB_16.getMessage(), new Object[]{status.getStatusCode(), status, message}));
            case CLIENT_ERROR:
               switch (status) {
                  case REQUEST_TIMEOUT:
                     throw new ControlHubTimeoutError(status, Utils.format(ControlHubErrors.CONTROL_HUB_07.getMessage(), new Object[]{status.getStatusCode(), status, message}));
                  case UNAUTHORIZED:
                     throw new ControlHubUnauthorizedError(status, Utils.format(ControlHubErrors.CONTROL_HUB_19.getMessage(), new Object[]{status.getStatusCode(), status, message}));
                  default:
                     throw new ControlHubClientError(status, Utils.format(ControlHubErrors.CONTROL_HUB_03.getMessage(), new Object[]{status.getStatusCode(), status, message}));
               }
            default:
               throw new ControlHubApiError(status, Utils.format(ControlHubErrors.CONTROL_HUB_17.getMessage(), new Object[]{status.getStatusCode(), status, message}));
         }
      }
   }

   @VisibleForTesting
   public WebTarget addQueryParameters(String url, Map queryParams) {
      WebTarget target = this.controlHubConfig.getClientBuilder().build().target(url);

      Map.Entry parameter;
      for(Iterator var4 = queryParams.entrySet().iterator(); var4.hasNext(); target = target.queryParam((String)parameter.getKey(), new Object[]{parameter.getValue()})) {
         parameter = (Map.Entry)var4.next();
      }

      return target;
   }
}
