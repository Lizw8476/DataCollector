package com.streamsets.datacollector.event.dto;

import java.util.List;

public class PipelineStatusEvents implements Event {
   List<PipelineStatusEvent> pipelineStatusEventList;

   public List<PipelineStatusEvent> getPipelineStatusEventList() {
      return this.pipelineStatusEventList;
   }

   public void setPipelineStatusEventList(List<PipelineStatusEvent> pipelineStatusEventList) {
      this.pipelineStatusEventList = pipelineStatusEventList;
   }
}
