package com.streamsets.datacollector.execution.alerts;

import com.google.common.base.Strings;
import com.streamsets.datacollector.config.AuthenticationType;
import com.streamsets.datacollector.config.PipelineState;
import com.streamsets.datacollector.config.PipelineWebhookConfig;
import com.streamsets.datacollector.config.WebhookCommonConfig;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.event.json.MeterJson;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status.Family;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebHookNotifier implements StateEventListener {
   private static final Logger LOG = LoggerFactory.getLogger(WebHookNotifier.class);
   private static final String APPLICATION_JSON = "application/json";
   private final String pipelineId;
   private final String pipelineTitle;
   private final String rev;
   private final PipelineConfigBean pipelineConfigBean;
   private final RuntimeInfo runtimeInfo;
   private Set pipelineStates;
   private Map runtimeParameters;
   private static final DateTimeFormatter dateTimeFormat;

   public WebHookNotifier(String pipelineId, String pipelineTitle, String rev, PipelineConfigBean pipelineConfigBean, RuntimeInfo runtimeInfo, Map runtimeParameters) {
      this.pipelineId = pipelineId;
      this.pipelineTitle = pipelineTitle;
      this.rev = rev;
      this.pipelineConfigBean = pipelineConfigBean;
      this.runtimeInfo = runtimeInfo;
      this.runtimeParameters = runtimeParameters;
      this.pipelineStates = new HashSet();
      Iterator var7 = pipelineConfigBean.notifyOnStates.iterator();

      while(var7.hasNext()) {
         PipelineState s = (PipelineState)var7.next();
         this.pipelineStates.add(s.name());
      }

   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public String getRev() {
      return this.rev;
   }

   public void onStateChange(com.streamsets.datacollector.execution.PipelineState fromState, com.streamsets.datacollector.execution.PipelineState toState, String toStateJson, ThreadUsage threadUsage, Map offset) throws PipelineRuntimeException {
      if (toState.getExecutionMode() != ExecutionMode.SLAVE && this.pipelineId.equals(toState.getPipelineId()) && this.pipelineStates != null && this.pipelineStates.contains(toState.getStatus().name())) {
         Iterator var6 = this.pipelineConfigBean.webhookConfigs.iterator();

         while(true) {
            PipelineWebhookConfig webhookConfig;
            do {
               if (!var6.hasNext()) {
                  return;
               }

               webhookConfig = (PipelineWebhookConfig)var6.next();
            } while(StringUtils.isEmpty(webhookConfig.webhookUrl));

            Response response = null;

            try {
               String httpMethod = webhookConfig.httpMethod.toString();
               WebTarget webTarget = ClientBuilder.newClient().target(webhookConfig.webhookUrl);
               this.configurePasswordAuth(webhookConfig, webTarget);
               Invocation.Builder builder = webTarget.request();
               Iterator var12 = webhookConfig.headers.keySet().iterator();

               while(var12.hasNext()) {
                  String headerKey = (String)var12.next();
                  builder.header(headerKey, webhookConfig.headers.get(headerKey));
               }

               if (!"POST".equals(httpMethod) && !"PUT".equals(httpMethod)) {
                  response = builder.method(httpMethod);
               } else {
                  String payload = webhookConfig.payload.replace("{{PIPELINE_TITLE}}", this.escapeValue(Strings.nullToEmpty(this.pipelineTitle), webhookConfig.contentType)).replace("{{PIPELINE_URL}}", this.escapeValue(Strings.nullToEmpty(this.runtimeInfo.getBaseHttpUrl(true) + EmailTemplates.PipelineUrl.getTemplate() + toState.getPipelineId().replaceAll(" ", "%20")), webhookConfig.contentType)).replace("{{PIPELINE_STATE}}", this.escapeValue(Strings.nullToEmpty(toState.getStatus().toString()), webhookConfig.contentType)).replace("{{TIME}}", this.escapeValue(dateTimeFormat.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(toState.getTimeStamp()), ZoneId.systemDefault())), webhookConfig.contentType)).replace("{{PIPELINE_STATE_MESSAGE}}", this.escapeValue(Strings.nullToEmpty(toState.getMessage()), webhookConfig.contentType)).replace("{{PIPELINE_RUNTIME_PARAMETERS}}", Strings.nullToEmpty(StringEscapeUtils.escapeJson(ObjectMapperFactory.get().writeValueAsString(this.runtimeParameters)))).replace("{{PIPELINE_METRICS}}", Strings.nullToEmpty(StringEscapeUtils.escapeJson(toState.getMetrics())));
                  if (payload.contains("{{PIPELINE_INPUT_RECORDS_COUNT}}") || payload.contains("{{PIPELINE_OUTPUT_RECORDS_COUNT}}") || payload.contains("{{PIPELINE_ERROR_RECORDS_COUNT}}") || payload.contains("{{PIPELINE_ERROR_MESSAGES_COUNT}}")) {
                     long inputRecordsCount = 0L;
                     long outputRecordsCount = 0L;
                     long errorRecordsCount = 0L;
                     long errorMessagesCount = 0L;
                     if (toState.getMetrics() != null) {
                        MetricRegistryJson metricRegistryJson = (MetricRegistryJson)ObjectMapperFactory.get().readValue(toState.getMetrics(), MetricRegistryJson.class);
                        if (metricRegistryJson != null && metricRegistryJson.getMeters() != null) {
                           MeterJson batchInputRecords = (MeterJson)metricRegistryJson.getMeters().get("pipeline.batchInputRecords.meter");
                           if (batchInputRecords != null) {
                              inputRecordsCount = batchInputRecords.getCount();
                           }

                           MeterJson batchOutputRecords = (MeterJson)metricRegistryJson.getMeters().get("pipeline.batchOutputRecords.meter");
                           if (batchOutputRecords != null) {
                              outputRecordsCount = batchOutputRecords.getCount();
                           }

                           MeterJson batchErrorRecords = (MeterJson)metricRegistryJson.getMeters().get("pipeline.batchErrorRecords.meter");
                           if (batchErrorRecords != null) {
                              errorRecordsCount = batchErrorRecords.getCount();
                           }

                           MeterJson batchErrorMessagesRecords = (MeterJson)metricRegistryJson.getMeters().get("pipeline.batchErrorMessages.meter");
                           if (batchErrorMessagesRecords != null) {
                              errorMessagesCount = batchErrorMessagesRecords.getCount();
                           }
                        }
                     }

                     payload = payload.replace("{{PIPELINE_INPUT_RECORDS_COUNT}}", inputRecordsCount + "").replace("{{PIPELINE_OUTPUT_RECORDS_COUNT}}", outputRecordsCount + "").replace("{{PIPELINE_ERROR_RECORDS_COUNT}}", errorRecordsCount + "").replace("{{PIPELINE_ERROR_MESSAGES_COUNT}}", errorMessagesCount + "");
                  }

                  response = builder.method(httpMethod, Entity.entity(payload, webhookConfig.contentType));
               }

               LOG.info("Received status code '{}' ", response.getStatus());
               if (response.getStatusInfo().getFamily() != Family.SUCCESSFUL) {
                  LOG.error("Error calling Webhook URL, status code '{}': {}", response.getStatus(), response.readEntity(String.class));
               }
            } catch (Exception var29) {
               LOG.error("Error calling Webhook URL '{}' on state {}: {}", new Object[]{webhookConfig.webhookUrl, toState.getStatus().name(), var29.toString(), var29});
            } finally {
               if (response != null) {
                  response.close();
               }

            }
         }
      }
   }

   private void configurePasswordAuth(WebhookCommonConfig webhookConfig, WebTarget webTarget) throws StageException {
      if (webhookConfig.authType == AuthenticationType.BASIC) {
         webTarget.register(HttpAuthenticationFeature.basic(webhookConfig.username.get(), webhookConfig.password.get()));
      }

      if (webhookConfig.authType == AuthenticationType.DIGEST) {
         webTarget.register(HttpAuthenticationFeature.digest(webhookConfig.username.get(), webhookConfig.password.get()));
      }

      if (webhookConfig.authType == AuthenticationType.UNIVERSAL) {
         webTarget.register(HttpAuthenticationFeature.universal(webhookConfig.username.get(), webhookConfig.password.get()));
      }

   }

   private String escapeValue(String value, String contentType) {
      return "application/json".equals(contentType) ? StringEscapeUtils.escapeJson(value) : value;
   }

   static {
      dateTimeFormat = DateTimeFormatter.ofPattern(EmailTemplates.DateMask.getTemplate(), Locale.ENGLISH);
   }
}
