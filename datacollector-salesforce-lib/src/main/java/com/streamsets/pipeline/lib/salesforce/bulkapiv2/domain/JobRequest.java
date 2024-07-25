package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.ColumnDelimiter;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.ContentType;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobSelector;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.LineEnding;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Operation;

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
public class JobRequest {
   public Operation operation;
   public String query;
   public ContentType contentType;
   public ColumnDelimiter columnDelimiter;
   public LineEnding lineEnding;
   private String endpoint;
   private Double apiVersion;
   private JobSelector jobSelector;
   private String jobId;
   private String locator;
   private int maxRecords;

   public JobRequest(Bulk2SourceEnvironment environment) {
      this.contentType = ContentType.CSV;
      this.columnDelimiter = ColumnDelimiter.COMMA;
      this.lineEnding = LineEnding.CRLF;
      String endpoint = environment.getPartnerConnection().getConfig().getServiceEndpoint();
      this.endpoint = endpoint.substring(0, endpoint.indexOf("/services/Soap/"));
   }

   public JobRequest(Bulk2LookupProcessorEnvironment environment) {
      this.contentType = ContentType.CSV;
      this.columnDelimiter = ColumnDelimiter.COMMA;
      this.lineEnding = LineEnding.CRLF;
      String endpoint = environment.getPartnerConnection().getConfig().getServiceEndpoint();
      this.endpoint = endpoint.substring(0, endpoint.indexOf("/services/Soap/"));
   }

   public Operation getOperation() {
      return this.operation;
   }

   public JobRequest setOperation(Operation operation) {
      this.operation = operation;
      return this;
   }

   public String getQuery() {
      return this.query;
   }

   public JobRequest setQuery(String query) {
      this.query = query;
      return this;
   }

   public ContentType getContentType() {
      return this.contentType;
   }

   public JobRequest setContentType(ContentType contentType) {
      this.contentType = contentType;
      return this;
   }

   public ColumnDelimiter getColumnDelimiter() {
      return this.columnDelimiter;
   }

   public JobRequest setColumnDelimiter(ColumnDelimiter columnDelimiter) {
      this.columnDelimiter = columnDelimiter;
      return this;
   }

   public LineEnding getLineEnding() {
      return this.lineEnding;
   }

   public JobRequest setLineEnding(LineEnding lineEnding) {
      this.lineEnding = lineEnding;
      return this;
   }

   public String getEndpoint() {
      return this.endpoint;
   }

   public JobRequest setEndpoint(String endpoint) {
      this.endpoint = endpoint;
      return this;
   }

   public Double getApiVersion() {
      return this.apiVersion;
   }

   public JobRequest setApiVersion(Double apiVersion) {
      this.apiVersion = apiVersion;
      return this;
   }

   public JobSelector getJobSelector() {
      return this.jobSelector;
   }

   public JobRequest setJobSelector(JobSelector jobSelector) {
      this.jobSelector = jobSelector;
      return this;
   }

   public String getJobId() {
      return this.jobId;
   }

   public JobRequest setJobId(String jobId) {
      this.jobId = jobId;
      return this;
   }

   public String getLocator() {
      return this.locator;
   }

   public JobRequest setLocator(String locator) {
      this.locator = locator;
      return this;
   }

   public int getMaxRecords() {
      return this.maxRecords;
   }

   public JobRequest setMaxRecords(int maxRecords) {
      this.maxRecords = maxRecords;
      return this;
   }

   public String toString() {
      return "operation" + '=' + '\'' + this.operation + '\'' + " - " + "query" + '=' + '\'' + this.query + '\'' + " - " + "contentType" + '=' + '\'' + this.contentType + '\'' + " - " + "columnDelimiter" + '=' + '\'' + this.columnDelimiter + '\'' + " - " + "lineEnding" + '=' + '\'' + this.lineEnding + '\'' + " - " + "endpoint" + '=' + '\'' + this.endpoint + '\'' + " - " + "apiVersion" + '=' + '\'' + this.apiVersion + '\'' + " - " + "jobSelector" + '=' + '\'' + this.jobSelector + '\'' + " - " + "jobId" + '=' + '\'' + this.jobId + '\'' + " - " + "locator" + '=' + '\'' + this.locator + '\'' + " - " + "maxRecords" + '=' + '\'' + this.maxRecords + '\'';
   }
}
