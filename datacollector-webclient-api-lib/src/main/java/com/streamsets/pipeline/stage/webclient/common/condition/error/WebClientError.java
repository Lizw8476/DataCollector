package com.streamsets.pipeline.stage.webclient.common.condition.error;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum WebClientError implements ErrorCode {
   WEB_CLIENT_LOAD_0000("No Web Client adapter found.", "Module providing http implementation must provide a correct ./META-INF/services/com.streamsets.pipeline.stage.webclient.service.adapter.WebClientAdapter file.", "Check that all the necessary stage libraries are installed correctly."),
   WEB_CLIENT_LOAD_0001("More than one Web Client adapter found: {}.", "Module providing http implementation must provide a correct ./META-INF/services/com.streamsets.pipeline.stage.webclient.service.adapter.WebClientAdapter file.", "Check that all the necessary stage libraries are installed correctly."),
   WEB_CLIENT_SETUP_0000("Origin stage realm could not be initialized: {}.", "The different steps in method setup of realm class did not complete successfully.", "Check the linked error and make sure all stage settings are correct."),
   WEB_CLIENT_SETUP_0001("Processor stage realm could not be initialized: {}.", "The different steps in method setup of realm class did not complete successfully.", "Check the linked error and make sure all stage settings are correct."),
   WEB_CLIENT_SETUP_0002("Destination stage realm could not be initialized: {}.", "The different steps in method setup of realm class did not complete successfully.", "Check the linked error and make sure all stage settings are correct."),
   WEB_CLIENT_SETUP_0003("Origin Stage realm could not be created: {}.", "The constructor of realm class did not complete successfully.", "Enable logs at debug or trace level for additional information."),
   WEB_CLIENT_SETUP_0004("Origin Stage realm could not be created: {}.", "The constructor of realm class did not complete successfully.", "Enable logs at debug or trace level for additional information."),
   WEB_CLIENT_SETUP_0005("Origin Stage realm could not be created: {}.", "The constructor of realm class did not complete successfully.", "Enable logs at debug or trace level for additional information."),
   WEB_CLIENT_OFFSET_0000("JSON-based offsets cannot be deserialized with legacy algorithms: {} - {}.", "Stage code is invoking offset handler method to deserialize in legacy format, which is not supported for this stage.", "Enable logs at debug or trace level for additional information."),
   WEB_CLIENT_CONFIGURATION_0000("For ingestion mode Streaming data can only be collected as a stream.", "This is a constraint to avoid blocked threads and uncontrolled memory usage.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0001("The maximum time to wait to fill a batch must be -1 or greater than 0.", "Setting this value to 0 would produce very high cpu load.", "Choose a valid value. Value -1 will make the pipeline wait until batches are full"),
   WEB_CLIENT_CONFIGURATION_0002("Per-Status actions contains entries with no status specified.", "Per-Status actions must be configured for at least one http status.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0003("Per-Status actions contains entries with duplicate statuses specified.", "Per-Status actions must be configured without duplicate http statuses.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0004("Per-Timeout actions contains entries with no timeout type specified.", "Per-Timeout actions must be configured for at least one timeout type.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0005("Per-Timeout actions contains entries with duplicate timeout types specified.", "Per-Timeout actions must be configured without duplicate timeout types.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0006("Per-Status actions must contain one entry with the default status.", "This setting is necessary to configure fallback and default behaviour.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0007("Per-Status actions must contain only one entry with the default status.", "Specifying this status more than once would produce unpredictable results.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0008("Per-Timeout actions must contain one entry with the default timeout type.", "This setting is necessary to configure fallback and default behaviour.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0009("Per-Timeout actions must contain only one entry with the default timeout type.", "Specifying this timeout type more than once would produce unpredictable results.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0010("Per-Status actions contains more than one entry with the same status specified.", "Per-Status actions must be configured without overlapping http statuses.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0011("Per-Timeout actions contains more than one entry with the same timeout type specified.", "Per-Timeout actions must be configured without overlapping timeout types.", "Check the available settings combinations taking into account your use case."),
   WEB_CLIENT_CONFIGURATION_0012("Certificate chain cannot be empty.", "The certificate chain is empty.", "Configure the certificate chain."),
   WEB_CLIENT_CONFIGURATION_0013("Invalid or unsupported keystore algorithm: {}.", "The selected algorithm is invalid or unsupported.", "Select a supported algorithm."),
   WEB_CLIENT_CONFIGURATION_0014("Could not initialize remote keystore: {}.", "Web Client found an error while initializing the key manager factory.", "Please contact the engineering team."),
   WEB_CLIENT_RUNTIME_0000("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the global process processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0001("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the global process processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0002("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the global process processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0003("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the global process processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0004("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the global process processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0005("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the global process processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0006("Unexpected unhandled execution error: {}.", "An execution exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0007("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0008("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0009("Unexpected unhandled execution error: {}.", "An execution exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0010("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0011("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0012("Unexpected unhandled execution error: {}.", "An execution exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0013("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0014("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0015("Unexpected unhandled execution error: {}.", "An execution exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0016("Unexpected unhandled execution error: {}.", "An execution exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0017("Unexpected unhandled execution error: {}.", "An execution exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0018("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0019("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0020("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0021("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0022("Unexpected unhandled process error < {} >: {}.", "A generic exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0023("Unexpected unhandled system error < {} >: {}.", "A generic throwable was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0024("Unexpected unhandled error waiting for quest response < {} >: {}.", "A generic exception was raised by the thread processing http data.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0025("Unexpected unhandled process error: {}.", "A generic exception was raised by the processing plan.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0026("Unexpected unhandled system error: {}.", "A generic throwable was raised by the processing plan.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0027("Unexpected error creating data parser : {}", "Either data parser couldn't be created or response data is invalid.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0028("Unexpected error creating one record : {}", "Either data parser couldn't be created or response data is invalid.", "Check the linked error and previous messages in log."),
   WEB_CLIENT_RUNTIME_0029("Failed generating event record: {} .", "Either the record was not properly generated or the pipeline is not running properly.", "Check previous issues in initialization process."),
   WEB_CLIENT_RUNTIME_0030("Retry agent is null.", "Events for http request cannot be produced with null retry agent.", "Check previous issues in initialization process."),
   WEB_CLIENT_RUNTIME_0031("Retry agent state image has content in both status and a timeout records.", "Retry agent state image is in an inconsistent stage.", "Check previous issues in initialization process."),
   WEB_CLIENT_RUNTIME_0032("The http status group for {} has been determined as Default: {}", "This error requires additional investigation, as Default status group is only for internal use.", "Check previous issues in initialization process."),
   WEB_CLIENT_RUNTIME_0033("Web Client request finished with the unexpected http status {}", "This status was the answer from the endpoint server.", "Check destination server for additional information."),
   WEB_CLIENT_RUNTIME_0034("Web Client request finished with the http status {}", "This status was the answer from the endpoint server.", "Check destination server for additional information."),
   WEB_CLIENT_RUNTIME_0035("Web Client request finished with an unknown http status: {}", "This status was the answer from the endpoint server.", "Check destination server for additional information."),
   WEB_CLIENT_RUNTIME_0036("Web Client request finished with a wrong http status: {}", "This status was the answer from the endpoint server.", "Check destination server for additional information."),
   WEB_CLIENT_RUNTIME_0037("Result's outcome to evaluate is null", "This is an unexpected state that is hiding a coding issue.", "Please contact the Engineering team."),
   WEB_CLIENT_RUNTIME_0038("Result to evaluate is null", "This is an unexpected state that is hiding a coding issue.", "Please contact the Engineering team."),
   WEB_CLIENT_RUNTIME_0039("Exception to evaluate is null", "This is an unexpected state that is hiding a coding issue.", "Please contact the Engineering team."),
   WEB_CLIENT_RUNTIME_0040("Task need to be retried but there is no status or timeout record in retry agent state.", "This is an unexpected state that is hiding a coding issue.", "Please contact the Engineering team."),
   WEB_CLIENT_RUNTIME_0041("Retry agent could not be created : {}", "This is an unexpected state that is hiding a coding issue.", "Please contact the Engineering team."),
   WEB_CLIENT_RUNTIME_0042("SSL context could not be created.", "{} Key Algorithm '{}' is not supported.", "Please select a different key algorithm."),
   WEB_CLIENT_RUNTIME_0043("Cannot process credentials.", "This is a credential of type '{}'", "Please contact the Engineering team."),
   WEB_CLIENT_RUNTIME_0044("Proxy could not be created.", "Error processing proxy server url '{}': {}.", "Please check the proxy configuration."),
   WEB_CLIENT_RUNTIME_0045("Missing pagination field '{}' in record '{}'.", "Failed to find the specified field while paginating.", "Ensure the records contain the pagination field."),
   WEB_CLIENT_RUNTIME_0046("Missing pagination field '{}' in header.", "Failed to find the specified header while paginating.", "Ensure the records contain the pagination header."),
   WEB_CLIENT_RUNTIME_0047("Invalid field type '{}' for pagination field '{}' in record '{}', expected type '{}'.", "Encountered an invalid field type in the pagination field.", "Ensure the pagination field is of type '{}'."),
   WEB_CLIENT_RUNTIME_0048("Null endpoint in endpoint queue.", "Encountered a null URL in the endpoint queue.", "Please ensure the initial endpoint is correct and contact the engineering team."),
   WEB_CLIENT_RUNTIME_0049("Invalid result field type '{}' in record '{}'.", "The result field path must be a list.", "Ensure the result field path is a list."),
   WEB_CLIENT_RUNTIME_0050("Interrupted while adding URL '{}' to queue: {}", "The stage was interrupted while adding a new URL to the queue.", "Ensure the stage was stopped correctly or contact the engineering team."),
   WEB_CLIENT_RUNTIME_0051("Unrecognized method '{}' while evaluating the method expression.", "Failed to parse an HTTP method from the specified expression.", "Please verify that the method expression is correct."),
   WEB_CLIENT_RUNTIME_0052("Data exceeds the max data length in bytes < {} >", "Message data larger than the specified data length cannot be processed or written to error", "Please check the message data length."),
   WEB_CLIENT_RUNTIME_0053("Data from the Resource URL is null", "Data length of null cannot be compared with specified data length", "Please check the message data which is null."),
   WEB_CLIENT_RUNTIME_0054("Failed to read the data from Resource URL < {} > : {}.", "This is an unexpected state that might be hiding a coding issue.", "Please contact the Engineering team."),
   WEB_CLIENT_RUNTIME_0055("Invalid Signing key:'{}'.", "Error processing Signing key in OAuth2 authentication.", "Please check Signing key in OAuth2 configuration."),
   WEB_CLIENT_RUNTIME_0056("Cannot process JSON values in OAuth2 credentials: '{}'.", "Error processing OAuth2 JSON values.", "Please check JSON values in OAuth2 configuration."),
   WEB_CLIENT_RUNTIME_0057("Cannot process OAuth2 credentials: '{}'.", "Error processing OAuth2 credentials.", "Please check OAuth2 configuration."),
   WEB_CLIENT_RUNTIME_0058("Cannot process OAuth2 authentication with error code '{} {}' and error message:'{}'.", "Error processing OAuth2 authentication.", "Please check OAuth2 configuration."),
   WEB_CLIENT_RUNTIME_0059("Signing Algorithm not available:'{}'.", "Error processing Signing Algorithm in OAuth2 authentication.", "Please check Signing Algorithm in OAuth2 configuration."),
   WEB_CLIENT_RUNTIME_0060("Grant type '{}' is not supported in OAuth2.", "Error processing Grant type in OAuth2 authentication.", "Please check Grant type in OAuth2 configuration."),
   WEB_CLIENT_RUNTIME_0061("Access token could not be parsed in OAuth2 response.", "Access token not returned in OAuth2 authentication.", "Please check OAuth2 configuration."),
   WEB_CLIENT_RUNTIME_0062("Error while processing paginated records.", "Attempted to use a non-inputted paginator from the processor stage. This is most likely an implementation error.", "Please contact the engineering team."),
   WEB_CLIENT_RUNTIME_0063("Paginator not found.", "Failed to provide a paginator for input record {}. It may have been never created, or removed.", "Please contact the engineering team."),
   WEB_CLIENT_RUNTIME_0064("Null key at multi-paginator lookup.", "This is most likely and implementation error.", "Please contact the engineering team."),
   WEB_CLIENT_RUNTIME_0065("Missing value for request made for input record '{}'.", "The request returned an empty response.", "Please verify the request was correctly configured."),
   WEB_CLIENT_RUNTIME_0066("Two-Step work has not been implemented yet.", "The response endpoint is used to access the result of a request made to the request endpoint (Two-Step work).", "Please make sure two-step work is disabled and contact the engineering team."),
   WEB_CLIENT_LINK_0000("Unrecognized data interchange pattern: {}.", "Specified data interchange pattern has not been properly implemented.", "Either a wrong value was specified, or a new possible value was created and not implemented."),
   WEB_CLIENT_LINK_0001("Unrecognized batch write mode: {}.", "Specified batch write mode has not been properly implemented.", "Either a wrong value was specified, or a new possible value was created and not implemented."),
   WEB_CLIENT_LINK_0002("Unrecognized collect mode: {}.", "Specified collect mode has not been properly implemented.", "Either a wrong value was specified, or a new possible value was created and not implemented."),
   WEB_CLIENT_LINK_0003("Unrecognized grouping style: {}.", "Specified grouping style has not been properly implemented.", "Either a wrong value was specified, or a new possible value was created and not implemented."),
   WEB_CLIENT_LINK_0004("Unrecognized collect mode: {}.", "Specified collect mode has not been properly implemented.", "Either a wrong value was specified, or a new possible value was created and not implemented."),
   WEB_CLIENT_LINK_0005("Unrecognized http status group mode: {}.", "Specified http status group has not been properly implemented.", "Either a wrong value was specified, or a new possible value was created and not implemented.");

   private final String message;
   private final String explanation;
   private final String remediation;

   private WebClientError(String message, String explanation, String remediation) {
      this.message = message;
      this.explanation = explanation;
      this.remediation = remediation;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   public String getTechnicalMessage() {
      return this.explanation;
   }

   public String getRemediationSteps() {
      return this.remediation;
   }

   // $FF: synthetic method
   private static WebClientError[] $values() {
      return new WebClientError[]{WEB_CLIENT_LOAD_0000, WEB_CLIENT_LOAD_0001, WEB_CLIENT_SETUP_0000, WEB_CLIENT_SETUP_0001, WEB_CLIENT_SETUP_0002, WEB_CLIENT_SETUP_0003, WEB_CLIENT_SETUP_0004, WEB_CLIENT_SETUP_0005, WEB_CLIENT_OFFSET_0000, WEB_CLIENT_CONFIGURATION_0000, WEB_CLIENT_CONFIGURATION_0001, WEB_CLIENT_CONFIGURATION_0002, WEB_CLIENT_CONFIGURATION_0003, WEB_CLIENT_CONFIGURATION_0004, WEB_CLIENT_CONFIGURATION_0005, WEB_CLIENT_CONFIGURATION_0006, WEB_CLIENT_CONFIGURATION_0007, WEB_CLIENT_CONFIGURATION_0008, WEB_CLIENT_CONFIGURATION_0009, WEB_CLIENT_CONFIGURATION_0010, WEB_CLIENT_CONFIGURATION_0011, WEB_CLIENT_CONFIGURATION_0012, WEB_CLIENT_CONFIGURATION_0013, WEB_CLIENT_CONFIGURATION_0014, WEB_CLIENT_RUNTIME_0000, WEB_CLIENT_RUNTIME_0001, WEB_CLIENT_RUNTIME_0002, WEB_CLIENT_RUNTIME_0003, WEB_CLIENT_RUNTIME_0004, WEB_CLIENT_RUNTIME_0005, WEB_CLIENT_RUNTIME_0006, WEB_CLIENT_RUNTIME_0007, WEB_CLIENT_RUNTIME_0008, WEB_CLIENT_RUNTIME_0009, WEB_CLIENT_RUNTIME_0010, WEB_CLIENT_RUNTIME_0011, WEB_CLIENT_RUNTIME_0012, WEB_CLIENT_RUNTIME_0013, WEB_CLIENT_RUNTIME_0014, WEB_CLIENT_RUNTIME_0015, WEB_CLIENT_RUNTIME_0016, WEB_CLIENT_RUNTIME_0017, WEB_CLIENT_RUNTIME_0018, WEB_CLIENT_RUNTIME_0019, WEB_CLIENT_RUNTIME_0020, WEB_CLIENT_RUNTIME_0021, WEB_CLIENT_RUNTIME_0022, WEB_CLIENT_RUNTIME_0023, WEB_CLIENT_RUNTIME_0024, WEB_CLIENT_RUNTIME_0025, WEB_CLIENT_RUNTIME_0026, WEB_CLIENT_RUNTIME_0027, WEB_CLIENT_RUNTIME_0028, WEB_CLIENT_RUNTIME_0029, WEB_CLIENT_RUNTIME_0030, WEB_CLIENT_RUNTIME_0031, WEB_CLIENT_RUNTIME_0032, WEB_CLIENT_RUNTIME_0033, WEB_CLIENT_RUNTIME_0034, WEB_CLIENT_RUNTIME_0035, WEB_CLIENT_RUNTIME_0036, WEB_CLIENT_RUNTIME_0037, WEB_CLIENT_RUNTIME_0038, WEB_CLIENT_RUNTIME_0039, WEB_CLIENT_RUNTIME_0040, WEB_CLIENT_RUNTIME_0041, WEB_CLIENT_RUNTIME_0042, WEB_CLIENT_RUNTIME_0043, WEB_CLIENT_RUNTIME_0044, WEB_CLIENT_RUNTIME_0045, WEB_CLIENT_RUNTIME_0046, WEB_CLIENT_RUNTIME_0047, WEB_CLIENT_RUNTIME_0048, WEB_CLIENT_RUNTIME_0049, WEB_CLIENT_RUNTIME_0050, WEB_CLIENT_RUNTIME_0051, WEB_CLIENT_RUNTIME_0052, WEB_CLIENT_RUNTIME_0053, WEB_CLIENT_RUNTIME_0054, WEB_CLIENT_RUNTIME_0055, WEB_CLIENT_RUNTIME_0056, WEB_CLIENT_RUNTIME_0057, WEB_CLIENT_RUNTIME_0058, WEB_CLIENT_RUNTIME_0059, WEB_CLIENT_RUNTIME_0060, WEB_CLIENT_RUNTIME_0061, WEB_CLIENT_RUNTIME_0062, WEB_CLIENT_RUNTIME_0063, WEB_CLIENT_RUNTIME_0064, WEB_CLIENT_RUNTIME_0065, WEB_CLIENT_RUNTIME_0066, WEB_CLIENT_LINK_0000, WEB_CLIENT_LINK_0001, WEB_CLIENT_LINK_0002, WEB_CLIENT_LINK_0003, WEB_CLIENT_LINK_0004, WEB_CLIENT_LINK_0005};
   }
}
