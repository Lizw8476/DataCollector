package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.ContentType;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobState;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobType;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.LineEnding;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Operation;
import java.io.InputStream;

@JsonInclude(Include.NON_EMPTY)
@JsonIgnoreProperties(
   ignoreUnknown = true
)
@JsonAutoDetect(
   fieldVisibility = Visibility.PUBLIC_ONLY,
   creatorVisibility = Visibility.NONE,
   getterVisibility = Visibility.NONE,
   isGetterVisibility = Visibility.NONE,
   setterVisibility = Visibility.NONE
)
public class JobResponse {
   public String id;
   public Operation operation;
   public String object;
   public String createdById;
   public String createdDate;
   public String systemModstamp;
   public JobState state;
   public String concurrencyMode;
   public ContentType contentType;
   public Double apiVersion;
   public LineEnding lineEnding;
   public String columnDelimiter;
   public String assignmentRuleId;
   public JobType jobType;
   public String contentUrl;
   public String externalIdFieldName;
   public Integer numberRecordsProcessed;
   public Integer numberRecordsFailed;
   public Integer totalProcessingTime;
   public Integer apiActiveProcessingTime;
   public Integer apexProcessingTime;
   public Integer retries;
   public String erroCode;
   public String message;
   public String errorMessage;
   private String locator;
   private int numberOfRecords;
   private InputStream inputStream;

   public String getId() {
      return this.id;
   }

   public JobResponse setId(String id) {
      this.id = id;
      return this;
   }

   public Operation getOperation() {
      return this.operation;
   }

   public JobResponse setOperation(Operation operation) {
      this.operation = operation;
      return this;
   }

   public String getObject() {
      return this.object;
   }

   public JobResponse setObject(String object) {
      this.object = object;
      return this;
   }

   public String getCreatedById() {
      return this.createdById;
   }

   public JobResponse setCreatedById(String createdById) {
      this.createdById = createdById;
      return this;
   }

   public String getCreatedDate() {
      return this.createdDate;
   }

   public JobResponse setCreatedDate(String createdDate) {
      this.createdDate = createdDate;
      return this;
   }

   public String getSystemModstamp() {
      return this.systemModstamp;
   }

   public JobResponse setSystemModstamp(String systemModstamp) {
      this.systemModstamp = systemModstamp;
      return this;
   }

   public JobState getState() {
      return this.state;
   }

   public JobResponse setState(JobState state) {
      this.state = state;
      return this;
   }

   public String getConcurrencyMode() {
      return this.concurrencyMode;
   }

   public JobResponse setConcurrencyMode(String concurrencyMode) {
      this.concurrencyMode = concurrencyMode;
      return this;
   }

   public ContentType getContentType() {
      return this.contentType;
   }

   public JobResponse setContentType(ContentType contentType) {
      this.contentType = contentType;
      return this;
   }

   public Double getApiVersion() {
      return this.apiVersion;
   }

   public JobResponse setApiVersion(Double apiVersion) {
      this.apiVersion = apiVersion;
      return this;
   }

   public LineEnding getLineEnding() {
      return this.lineEnding;
   }

   public JobResponse setLineEnding(LineEnding lineEnding) {
      this.lineEnding = lineEnding;
      return this;
   }

   public String getColumnDelimiter() {
      return this.columnDelimiter;
   }

   public JobResponse setColumnDelimiter(String columnDelimiter) {
      this.columnDelimiter = columnDelimiter;
      return this;
   }

   public String getAssignmentRuleId() {
      return this.assignmentRuleId;
   }

   public JobResponse setAssignmentRuleId(String assignmentRuleId) {
      this.assignmentRuleId = assignmentRuleId;
      return this;
   }

   public JobType getJobType() {
      return this.jobType;
   }

   public JobResponse setJobType(JobType jobType) {
      this.jobType = jobType;
      return this;
   }

   public String getContentUrl() {
      return this.contentUrl;
   }

   public JobResponse setContentUrl(String contentUrl) {
      this.contentUrl = contentUrl;
      return this;
   }

   public String getExternalIdFieldName() {
      return this.externalIdFieldName;
   }

   public JobResponse setExternalIdFieldName(String externalIdFieldName) {
      this.externalIdFieldName = externalIdFieldName;
      return this;
   }

   public Integer getNumberRecordsProcessed() {
      return this.numberRecordsProcessed;
   }

   public JobResponse setNumberRecordsProcessed(Integer numberRecordsProcessed) {
      this.numberRecordsProcessed = numberRecordsProcessed;
      return this;
   }

   public Integer getNumberRecordsFailed() {
      return this.numberRecordsFailed;
   }

   public JobResponse setNumberRecordsFailed(Integer numberRecordsFailed) {
      this.numberRecordsFailed = numberRecordsFailed;
      return this;
   }

   public Integer getTotalProcessingTime() {
      return this.totalProcessingTime;
   }

   public JobResponse setTotalProcessingTime(Integer totalProcessingTime) {
      this.totalProcessingTime = totalProcessingTime;
      return this;
   }

   public Integer getApiActiveProcessingTime() {
      return this.apiActiveProcessingTime;
   }

   public JobResponse setApiActiveProcessingTime(Integer apiActiveProcessingTime) {
      this.apiActiveProcessingTime = apiActiveProcessingTime;
      return this;
   }

   public Integer getApexProcessingTime() {
      return this.apexProcessingTime;
   }

   public JobResponse setApexProcessingTime(Integer apexProcessingTime) {
      this.apexProcessingTime = apexProcessingTime;
      return this;
   }

   public Integer getRetries() {
      return this.retries;
   }

   public JobResponse setRetries(Integer retries) {
      this.retries = retries;
      return this;
   }

   public String getErroCode() {
      return this.erroCode;
   }

   public JobResponse setErroCode(String erroCode) {
      this.erroCode = erroCode;
      return this;
   }

   public String getMessage() {
      return this.message;
   }

   public JobResponse setMessage(String message) {
      this.message = message;
      return this;
   }

   public String getErrorMessage() {
      return this.errorMessage;
   }

   public JobResponse setErrorMessage(String errorMessage) {
      this.errorMessage = errorMessage;
      return this;
   }

   public String getLocator() {
      return this.locator;
   }

   public JobResponse setLocator(String locator) {
      this.locator = locator;
      return this;
   }

   public int getNumberOfRecords() {
      return this.numberOfRecords;
   }

   public JobResponse setNumberOfRecords(int numberOfRecords) {
      this.numberOfRecords = numberOfRecords;
      return this;
   }

   public InputStream getInputStream() {
      return this.inputStream;
   }

   public JobResponse setInputStream(InputStream inputStream) {
      this.inputStream = inputStream;
      return this;
   }

   public String toString() {
      return "id" + '=' + '\'' + this.id + '\'' + " - " + "operation" + '=' + '\'' + this.operation + '\'' + " - " + "object" + '=' + '\'' + this.object + '\'' + " - " + "createdById" + '=' + '\'' + this.createdById + '\'' + " - " + "createdDate" + '=' + '\'' + this.createdDate + '\'' + " - " + "systemModstamp" + '=' + '\'' + this.systemModstamp + '\'' + " - " + "state" + '=' + '\'' + this.state + '\'' + " - " + "concurrencyMode" + '=' + '\'' + this.concurrencyMode + '\'' + " - " + "contentType" + '=' + '\'' + this.contentType + '\'' + " - " + "apiVersion" + '=' + '\'' + this.apiVersion + '\'' + " - " + "lineEnding" + '=' + '\'' + this.lineEnding + '\'' + " - " + "columnDelimiter" + '=' + '\'' + this.columnDelimiter + '\'' + " - " + "assignmentRuleId" + '=' + '\'' + this.assignmentRuleId + '\'' + " - " + "jobType" + '=' + '\'' + this.jobType + '\'' + " - " + "contentUrl" + '=' + '\'' + this.contentUrl + '\'' + " - " + "externalIdFieldName" + '=' + '\'' + this.externalIdFieldName + '\'' + " - " + "numberRecordsProcessed" + '=' + '\'' + this.numberRecordsProcessed + '\'' + " - " + "numberRecordsFailed" + '=' + '\'' + this.numberRecordsFailed + '\'' + " - " + "totalProcessingTime" + '=' + '\'' + this.totalProcessingTime + '\'' + " - " + "apiActiveProcessingTime" + '=' + '\'' + this.apiActiveProcessingTime + '\'' + " - " + "apexProcessingTime" + '=' + '\'' + this.apexProcessingTime + '\'' + " - " + "retries" + '=' + '\'' + this.retries + '\'' + " - " + "erroCode" + '=' + '\'' + this.erroCode + '\'' + " - " + "message" + '=' + '\'' + this.message + '\'' + " - " + "errorMessage" + '=' + '\'' + this.errorMessage + '\'' + " - " + "locator" + '=' + '\'' + this.locator + '\'' + " - " + "numberOfRecords" + '=' + '\'' + this.numberOfRecords + '\'';
   }
}
