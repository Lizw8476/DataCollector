package com.streamsets.datacollector.execution.alerts;

import com.codahale.metrics.Gauge;
import com.codahale.metrics.MetricRegistry;
import com.google.common.base.Strings;
import com.streamsets.datacollector.alerts.AlertsUtil;
import com.streamsets.datacollector.config.AuthenticationType;
import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.datacollector.config.RuleDefinition;
import com.streamsets.datacollector.config.RuleDefinitionsWebhookConfig;
import com.streamsets.datacollector.config.WebhookCommonConfig;
import com.streamsets.datacollector.creation.ErrorInformationLevel;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.email.EmailException;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.StageException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AlertManager {
   private static Logger LOG = LoggerFactory.getLogger(AlertManager.class);
   private final String pipelineId;
   private final String pipelineTitle;
   private final String revision;
   private final EmailSender emailSender;
   private final MetricRegistry metrics;
   private final RuntimeInfo runtimeInfo;
   private final EventListenerManager eventListenerManager;
   private static final DateTimeFormatter dateTimeFormat;

   public AlertManager(String pipelineId, String pipelineTitle, String revision, EmailSender emailSender, MetricRegistry metrics, RuntimeInfo runtimeInfo, EventListenerManager eventListenerManager) {
      this.pipelineId = pipelineId;
      this.pipelineTitle = pipelineTitle;
      this.revision = revision;
      this.emailSender = emailSender;
      this.metrics = metrics;
      this.runtimeInfo = runtimeInfo;
      this.eventListenerManager = eventListenerManager;
   }

   public void alert(List emailIds, ErrorInformationLevel errorInformationLevel, Throwable throwable) {
      String errorCode = this.getErrorCode(throwable, errorInformationLevel);
      long timestamp = throwable instanceof PipelineException ? ((PipelineException)throwable).getErrorMessage().getTimestamp() : System.currentTimeMillis();

      try {
         String subject = EmailTemplates.AlertSubject.getTemplate() + "ERROR";
         EmailBody emailBody;
         switch (errorInformationLevel) {
            case FULL_ERROR_INFORMATION:
               LOG.warn("Sensitive information may be sent over mail if the Error Information Level property is set to \"{}\". Consider using other information values if sensitive data is being treated in this pipeline.", ErrorInformationLevel.FULL_ERROR_INFORMATION.getLabel());
               emailBody = new EmailBody(EmailTemplates.ErrorAlertWithFullInformation.getTemplate());
               emailBody.define(EmailTemplates.ErrorAlertWithFullInformationParameters.error_code.name(), errorCode);
               StringWriter stringWriter = new StringWriter();
               throwable.printStackTrace(new PrintWriter(stringWriter));
               emailBody.define(EmailTemplates.ErrorAlertWithFullInformationParameters.description.name(), Strings.nullToEmpty(stringWriter.toString()));
               subject = subject + ": " + (throwable instanceof PipelineException ? throwable.getLocalizedMessage() : throwable);
               break;
            case NO_ERROR_DETAILS:
               emailBody = new EmailBody(EmailTemplates.ErrorAlertWithoutErrorDescription.getTemplate());
               emailBody.define(EmailTemplates.ErrorAlertWithoutErrorDescriptionParameters.error_code.name(), errorCode);
               subject = subject + ": " + errorCode;
               break;
            default:
               if (errorInformationLevel != ErrorInformationLevel.NO_ERROR_INFORMATION) {
                  LOG.error("An unexpected value has been set as the error information level. The email will be sent with the lowest level of information, check the logs to get more information regarding the error.");
               }

               emailBody = new EmailBody(EmailTemplates.ErrorAlertWithoutErrorInformation.getTemplate());
         }

         emailBody.define(EmailTemplates.GenericEmailParameters.pipeline_name.name(), Strings.nullToEmpty(this.pipelineTitle));
         emailBody.define(EmailTemplates.GenericEmailParameters.time.name(), dateTimeFormat.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())));
         emailBody.define(EmailTemplates.GenericEmailParameters.url.name(), this.runtimeInfo.getBaseHttpUrl(true) + EmailTemplates.PipelineUrl.getTemplate() + this.pipelineId);
         if (LOG.isDebugEnabled()) {
            LOG.debug("Email Alert: subject = {}, body = {}", subject, emailBody.getEmailBody());
         }

         if (this.emailSender == null) {
            LOG.error("Email Sender is not configured. Alert with message '{}' will not be sent via email:", emailBody, throwable);
         } else {
            this.emailSender.send(emailIds, subject, emailBody.getEmailBody());
         }
      } catch (EmailException var10) {
         LOG.error("Error sending alert email, reason: {}", var10.toString(), var10);
      }

   }

   private String getErrorCode(Throwable throwable, ErrorInformationLevel errorInformationLevel) {
      String errorCode = "UNKNOWN";
      if (throwable instanceof PipelineException) {
         errorCode = ((PipelineException)throwable).getErrorCode().getCode();
      } else if (errorInformationLevel != ErrorInformationLevel.FULL_ERROR_INFORMATION && throwable instanceof StageException) {
         errorCode = ((StageException)throwable).getErrorCode().getCode();
      }

      return errorCode;
   }

   public void alert(Object value, RuleDefinitionsConfigBean ruleDefinitionsConfigBean, RuleDefinition ruleDefinition) {
      Gauge gauge = MetricsConfigurator.getGauge(this.metrics, AlertsUtil.getAlertGaugeName(ruleDefinition.getId()));
      if (gauge == null) {
         Gauge alertResponseGauge = AlertManagerHelper.createAlertResponseGauge(this.pipelineId, this.revision, this.metrics, value, ruleDefinition);
         this.eventListenerManager.broadcastAlerts(new AlertInfo(this.pipelineId, ruleDefinition, alertResponseGauge));
         if (ruleDefinition.isSendEmail()) {
            try {
               EmailBody emailBody = new EmailBody(EmailTemplates.MetricAlert.getTemplate());
               if (ruleDefinition instanceof DataRuleDefinition) {
                  emailBody.define(EmailTemplates.MetricAlertParameters.alert_name.name(), ((DataRuleDefinition)ruleDefinition).getLabel());
               } else {
                  emailBody.define(EmailTemplates.MetricAlertParameters.alert_name.name(), ruleDefinition.getAlertText());
               }

               emailBody.define(EmailTemplates.MetricAlertParameters.alert_value.name(), String.valueOf(value));
               emailBody.define(EmailTemplates.MetricAlertParameters.condition.name(), Strings.nullToEmpty(ruleDefinition.getCondition()));
               emailBody.define(EmailTemplates.GenericEmailParameters.pipeline_name.name(), Strings.nullToEmpty(this.pipelineTitle));
               emailBody.define(EmailTemplates.GenericEmailParameters.time.name(), dateTimeFormat.format(LocalDateTime.now()));
               emailBody.define(EmailTemplates.GenericEmailParameters.url.name(), this.runtimeInfo.getBaseHttpUrl(true) + EmailTemplates.PipelineUrl.getTemplate() + this.pipelineId);
               if (this.emailSender == null) {
                  LOG.error("Email Sender is not configured. Alert '{}' with message '{}' will not be sent via email.", ruleDefinition.getId(), emailBody.getEmailBody());
               } else {
                  this.emailSender.send(ruleDefinitionsConfigBean.emailIDs, EmailTemplates.AlertSubject.getTemplate() + ruleDefinition.getAlertText(), emailBody.getEmailBody());
               }
            } catch (EmailException var7) {
               LOG.error("Error sending alert email, reason: {}", var7.toString(), var7);
            }
         }

         if (ruleDefinitionsConfigBean != null && ruleDefinitionsConfigBean.webhookConfigs != null && !ruleDefinitionsConfigBean.webhookConfigs.isEmpty()) {
            this.invokeWebhook(value, ruleDefinitionsConfigBean, ruleDefinition);
         }
      } else {
         AlertManagerHelper.updateAlertGauge(gauge, value, ruleDefinition);
      }

   }

   public void alertException(Object value, RuleDefinition ruleDefinition) {
      AlertManagerHelper.alertException(this.pipelineId, this.revision, this.metrics, value, ruleDefinition);
   }

   private void invokeWebhook(Object value, RuleDefinitionsConfigBean ruleDefinitionsConfigBean, RuleDefinition ruleDefinition) {
      String alertName;
      if (ruleDefinition instanceof DataRuleDefinition) {
         alertName = ((DataRuleDefinition)ruleDefinition).getLabel();
      } else {
         alertName = ruleDefinition.getAlertText();
      }

      Iterator var5 = ruleDefinitionsConfigBean.webhookConfigs.iterator();

      while(true) {
         RuleDefinitionsWebhookConfig webhookConfig;
         do {
            if (!var5.hasNext()) {
               return;
            }

            webhookConfig = (RuleDefinitionsWebhookConfig)var5.next();
         } while(StringUtils.isEmpty(webhookConfig.webhookUrl));

         Response response = null;

         try {
            String httpMethod = webhookConfig.httpMethod.toString();
            WebTarget webTarget = ClientBuilder.newClient().target(webhookConfig.webhookUrl);
            this.configurePasswordAuth(webhookConfig, webTarget);
            Invocation.Builder builder = webTarget.request();
            Iterator var11 = webhookConfig.headers.keySet().iterator();

            while(var11.hasNext()) {
               String headerKey = (String)var11.next();
               builder.header(headerKey, webhookConfig.headers.get(headerKey));
            }

            if (!"POST".equals(httpMethod) && !"PUT".equals(httpMethod)) {
               response = builder.method(httpMethod);
            } else {
               String payload = webhookConfig.payload.replace("{{ALERT_TEXT}}", Strings.nullToEmpty(ruleDefinition.getAlertText())).replace("{{ALERT_NAME}}", Strings.nullToEmpty(alertName)).replace("{{ALERT_VALUE}}", String.valueOf(value)).replace("{{ALERT_CONDITION}}", Strings.nullToEmpty(ruleDefinition.getCondition())).replace("{{TIME}}", dateTimeFormat.format(LocalDateTime.now())).replace("{{PIPELINE_TITLE}}", Strings.nullToEmpty(this.pipelineTitle)).replace("{{PIPELINE_URL}}", this.runtimeInfo.getBaseHttpUrl(true) + EmailTemplates.PipelineUrl.getTemplate() + this.pipelineId.replaceAll(" ", "%20"));
               response = builder.method(httpMethod, Entity.entity(payload, webhookConfig.contentType));
            }

            if (response.getStatus() != Status.OK.getStatusCode()) {
               LOG.error("Error calling Webhook URL, status code '{}': {}", response.getStatus(), response.readEntity(String.class));
            }
         } catch (Exception var16) {
            LOG.error("Error calling Webhook URL : {}", var16.toString(), var16);
         } finally {
            if (response != null) {
               response.close();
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

   static {
      dateTimeFormat = DateTimeFormatter.ofPattern(EmailTemplates.DateMask.getTemplate(), Locale.ENGLISH);
   }
}
