package com.streamsets.datacollector.execution.alerts;

import com.google.common.base.Strings;
import com.streamsets.datacollector.creation.ErrorInformationLevel;
import com.streamsets.datacollector.email.EmailException;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import com.streamsets.pipeline.api.ExecutionMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmailNotifier implements StateEventListener {
   private static final Logger LOG = LoggerFactory.getLogger(EmailNotifier.class);
   private final String pipelineId;
   private final String pipelineTitle;
   private final String rev;
   private final RuntimeInfo runtimeInfo;
   private final EmailSender emailSender;
   private final List emails;
   private final Set pipelineStates;
   private final ErrorInformationLevel errorInformationLevel;
   private static final DateTimeFormatter dateTimeFormat;

   public EmailNotifier(String pipelineId, String pipelineTitle, String rev, RuntimeInfo runtimeInfo, EmailSender emailSender, List emails, Set pipelineStates, ErrorInformationLevel errorInformationLevel) {
      this.pipelineId = pipelineId;
      this.pipelineTitle = pipelineTitle;
      this.rev = rev;
      this.runtimeInfo = runtimeInfo;
      this.emailSender = emailSender;
      this.emails = emails;
      this.pipelineStates = pipelineStates;
      this.errorInformationLevel = errorInformationLevel;
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public String getRev() {
      return this.rev;
   }

   public void onStateChange(PipelineState fromState, PipelineState toState, String toStateJson, ThreadUsage threadUsage, Map offset) throws PipelineRuntimeException {
      if (toState.getExecutionMode() != ExecutionMode.SLAVE && this.pipelineId.equals(toState.getPipelineId()) && this.pipelineStates != null && this.pipelineStates.contains(toState.getStatus().name())) {
         LOG.debug("Generating email notification for state {}", toState.getStatus().name());
         String subject;
         EmailBody emailBody;
         switch (toState.getStatus()) {
            case START_ERROR:
            case RUNNING_ERROR:
            case STOP_ERROR:
            case RUN_ERROR:
               emailBody = this.createErrorNotificationEmailBody(toState);
               subject = EmailTemplates.AlertSubject.getTemplate() + this.pipelineTitle + " - ERROR";
               break;
            case STOPPED:
               emailBody = new EmailBody(EmailTemplates.PipelineStateChange.getTemplate());
               emailBody.define(EmailTemplates.PipelineStateChangeParameters.message.name(), "was stopped");
               subject = EmailTemplates.AlertSubject.getTemplate() + this.pipelineTitle + " - STOPPED";
               break;
            case FINISHED:
               emailBody = new EmailBody(EmailTemplates.PipelineStateChange.getTemplate());
               emailBody.define(EmailTemplates.PipelineStateChangeParameters.message.name(), "finished executing");
               subject = EmailTemplates.AlertSubject.getTemplate() + this.pipelineTitle + " - FINISHED";
               break;
            case RUNNING:
               emailBody = new EmailBody(EmailTemplates.PipelineStateChange.getTemplate());
               emailBody.define(EmailTemplates.PipelineStateChangeParameters.message.name(), "started executing");
               subject = EmailTemplates.AlertSubject.getTemplate() + this.pipelineTitle + " - RUNNING";
               break;
            case DISCONNECTED:
               emailBody = new EmailBody(EmailTemplates.SDCStateChange.getTemplate());
               emailBody.define(EmailTemplates.SDCStateChangeParameters.message.name(), "was shut down");
               subject = EmailTemplates.AlertSubject.getTemplate() + this.pipelineTitle + " - DISCONNECTED";
               break;
            case CONNECTING:
               emailBody = new EmailBody(EmailTemplates.SDCStateChange.getTemplate());
               emailBody.define(EmailTemplates.SDCStateChangeParameters.message.name(), "was started");
               subject = EmailTemplates.AlertSubject.getTemplate() + this.pipelineTitle + " - CONNECTING";
               break;
            default:
               throw new IllegalStateException("Unexpected PipelineState " + toState);
         }

         emailBody.define(EmailTemplates.GenericEmailParameters.pipeline_name.name(), Strings.nullToEmpty(this.pipelineTitle));
         emailBody.define(EmailTemplates.GenericEmailParameters.time.name(), dateTimeFormat.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(toState.getTimeStamp()), ZoneId.systemDefault())));
         emailBody.define(EmailTemplates.GenericEmailParameters.url.name(), this.runtimeInfo.getBaseHttpUrl(true) + EmailTemplates.PipelineUrl.getTemplate() + toState.getPipelineId().replaceAll(" ", "%20"));

         try {
            this.emailSender.send(this.emails, subject, emailBody.getEmailBody());
         } catch (EmailException var9) {
            LOG.error("Error sending email on status change {}: '{}'", new Object[]{toState.getStatus().name(), var9.toString(), var9});
         }
      }

   }

   private EmailBody createErrorNotificationEmailBody(PipelineState toState) {
      EmailBody emailBody;
      switch (this.errorInformationLevel) {
         case FULL_ERROR_INFORMATION:
            LOG.warn("Sensitive information may be sent over mail if the Error Alert Information Level is set to \"{}\". Consider using other information values if sensitive data is being treated in this pipeline.", ErrorInformationLevel.FULL_ERROR_INFORMATION.getLabel());
            emailBody = new EmailBody(EmailTemplates.ErrorNotificationWithFullInformation.getTemplate());
            emailBody.define(EmailTemplates.ErrorNotificationWithFullInformationParameters.description.name(), Strings.nullToEmpty(toState.getMessage()));
            break;
         case NO_ERROR_DETAILS:
            String errorMessage = toState.getMessage();
            String errorCode = null;
            if (toState.getAttributes().containsKey("ERROR_CODE")) {
               errorCode = toState.getAttributes().get("ERROR_CODE").toString();
            } else if (errorMessage != null) {
               Pattern pattern = Pattern.compile("[A-Z]+_[0-9]+ - .*", 32);
               if (pattern.matcher(errorMessage).matches()) {
                  errorCode = errorMessage.split(" ", 2)[0];
               }
            }

            if (errorCode != null) {
               emailBody = new EmailBody(EmailTemplates.ErrorNotificationWithoutErrorDescription.getTemplate());
               emailBody.define(EmailTemplates.ErrorNotificationWithoutErrorDescriptionParameters.error_code.name(), errorCode);
            } else {
               LOG.error("Could not recover the error code while creating the error notification.The email will be sent with the lowest level of information, check the logs to get more information regarding the error.");
               emailBody = new EmailBody(EmailTemplates.ErrorNotificationWithoutErrorInformation.getTemplate());
            }
            break;
         default:
            if (this.errorInformationLevel != ErrorInformationLevel.NO_ERROR_INFORMATION) {
               LOG.error("An unexpected value has been set as the error information level. The email will be sent with the lowest level of information, check the logs to get more information regarding the error.");
            }

            emailBody = new EmailBody(EmailTemplates.ErrorNotificationWithoutErrorInformation.getTemplate());
      }

      return emailBody;
   }

   static {
      dateTimeFormat = DateTimeFormatter.ofPattern(EmailTemplates.DateMask.getTemplate(), Locale.ENGLISH);
   }
}
