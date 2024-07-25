package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.execution.PreviewOutput;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.preview.common.PreviewOutputImpl;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import com.streamsets.datacollector.runner.StageOutput;
import org.apache.commons.collections.CollectionUtils;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class PreviewOutputJson {
   private final PreviewOutput previewOutput;

   @JsonCreator
   public PreviewOutputJson(@JsonProperty("status") PreviewStatus status, @JsonProperty("issues") IssuesJson issues, @JsonProperty("batchesOutput") List<List<StageOutputJson>> batchesOutput,
                            @JsonProperty("message") String message, @JsonProperty("errorStackTrace") String errorStackTrace, @JsonProperty("antennaDoctorMessages") List<AntennaDoctorMessageJson> antennaDoctorMessages) {
      List<List<StageOutput>> output = new ArrayList<>();
      if (CollectionUtils.isNotEmpty(batchesOutput)) {
         output.addAll(batchesOutput.stream().map(BeanHelper::unwrapStageOutput).collect(Collectors.toList()));
      }

      this.previewOutput = new PreviewOutputImpl(status,
              issues != null ? issues.getIssues() : null, output, message, errorStackTrace,
              BeanHelper.unwrapAntennaDoctorMessages(antennaDoctorMessages));
   }

   PreviewOutputJson(PreviewOutput previewOutput) {
      this.previewOutput = previewOutput;
   }

   public PreviewStatus getStatus() {
      return this.previewOutput.getStatus();
   }

   public IssuesJson getIssues() {
      return BeanHelper.wrapIssues(this.previewOutput.getIssues());
   }

   public List<List<StageOutputJson>> getBatchesOutput() {
      return BeanHelper.wrapStageOutputLists(this.previewOutput.getOutput());
   }

   public String getMessage() {
      return this.previewOutput.getMessage();
   }

   public String getErrorStackTrace() {
      return this.previewOutput.getErrorStackTrace();
   }

   public List<AntennaDoctorMessageJson> getAntennaDoctorMessages() {
      return BeanHelper.wrapAntennaDoctorMessages(this.previewOutput.getAntennaDoctorMessages());
   }

   @JsonIgnore
   public PreviewOutput getPreviewOutput() {
      return this.previewOutput;
   }
}
