package com.streamsets.pipeline.lib.dirspooler;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SPOOLDIR_00("Failed to archive file '{}'", "Failed during postprocessing archiving file '{}'. Reason: {}", ""),
   SPOOLDIR_01("Failed to read file '{}'", "Failed to read file '{}' at position '{}'. Reason: {}", ""),
   SPOOLDIR_02("Record in file '{}' exceeds the maximum length", "Object in file '{}' at offset '{}' exceeds maximum length", ""),
   SPOOLDIR_04("File '{}' could not be fully processed", "File '{}' could not be fully processed, failed on offset '{}'. Reason: {}", ""),
   SPOOLDIR_06("Buffer Limit must be equal or greater than 64 KB", "Buffer Limit must be equal or greater than 64 KB", "Raise the configured value for 'Buffer Limit (KB)' to at least 64KB"),
   SPOOLDIR_12("The directory '{}' configured to read from does not exist", "The directory '{}' configured to read from does not exist", "Create the directory that you want to read from before starting the pipeline"),
   SPOOLDIR_13("The configured path to read from '{}' is not a directory", "The configured path to read from '{}' is not a directory", "Make sure the configured path points to a directory instead of a file"),
   SPOOLDIR_16("The configured file pattern '{}' is invalid", "The configured GLOB file pattern '{}' is invalid. Details: {}", ""),
   SPOOLDIR_18("The initial file configured to process '{}' does not match the configured pattern '{}'", "The initial file configured to process '{}' does not match the configured pattern '{}'", "Review the configured first file to process or update the pattern to match the file name"),
   SPOOLDIR_32("File Pattern cannot be empty"),
   SPOOLDIR_33("Failed to write offset", "Failed to write offset. Details: {}", ""),
   SPOOLDIR_34("Failed to read offset", "Failed to read offset. Details: {}", ""),
   SPOOLDIR_35("Failed to process file", "Runner failed to process file. Reason {}", ""),
   SPOOLDIR_36("", "Error when trying to get information for file or directory '{}'. Reason {}", ""),
   SPOOLDIR_37("Batch size configured at stage level ({}) is higher than the one configured in sdc.properties ({})", "Batch size configured at stage level ({}) is higher than the one configured in sdc.properties ({})", "Check the 'production.maxBatchSize' property in the [Advanced Thread Pool](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Configuration/DCConfig.html#task_lxk_kjw_1r) documentation for more information about it."),
   SPOOLDIR_38("Configured read directory, does not have read access permissions.", "Configured read directory, does not have read access permissions.", "Check permissions for user running SDC process in the filesystem"),
   SPOOLDIR_50("Exceeded max number '{}' of files in directory to spool.", "Exceeded max number '{}' of files in directory to spool.", "To allow the pipeline to spool more files, you may change this limit in the Max Files Hard Limit configuration, but be aware that the pipeline might take a long time to start."),
   SPOOLDIR_100("Failed to read JSON-based offset", "JSON-based offsets cannot be deserialized with legacy algorithms: {} - {}", "Enable logs at debug or trace level for additional information"),
   SPOOLDIR_105("Buffer Limit must be equal or greater than {}KB and equal or less than {}MB", "Buffer Limit must be equal or greater than {}KB and equal or less than {}MB", ""),
   SPOOLDIR_109("Unable to post-process object", "Unable to post-process object. Reason : {}", ""),
   SPOOLDIR_110("Unable to post-process object as error", "Unable to post-process object as error. Reason : {}", ""),
   SPOOLDIR_111("Failed to add file '{}' to the reading queue", "Error found while adding object with key '{}' to the queue: '{}'", "");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private Errors(String humanReadableMessage) {
      this(humanReadableMessage, "", "");
   }

   private Errors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
      this.humanReadableMessage = humanReadableMessage;
      this.technicalMessage = technicalMessage;
      this.remediationSteps = remediationSteps;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.humanReadableMessage;
   }

   public String getTechnicalMessage() {
      return this.technicalMessage.isEmpty() ? this.humanReadableMessage : this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{SPOOLDIR_00, SPOOLDIR_01, SPOOLDIR_02, SPOOLDIR_04, SPOOLDIR_06, SPOOLDIR_12, SPOOLDIR_13, SPOOLDIR_16, SPOOLDIR_18, SPOOLDIR_32, SPOOLDIR_33, SPOOLDIR_34, SPOOLDIR_35, SPOOLDIR_36, SPOOLDIR_37, SPOOLDIR_38, SPOOLDIR_50, SPOOLDIR_100, SPOOLDIR_105, SPOOLDIR_109, SPOOLDIR_110, SPOOLDIR_111};
   }
}
