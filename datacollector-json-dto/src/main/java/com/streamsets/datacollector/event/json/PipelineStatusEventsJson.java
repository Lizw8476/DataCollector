package com.streamsets.datacollector.event.json;

import java.util.List;

public class PipelineStatusEventsJson implements EventJson {
   List<PipelineStatusEventJson> pipelineStatusEventList;

   public List<PipelineStatusEventJson> getPipelineStatusEventList() {
      return this.pipelineStatusEventList;
   }

   public void setPipelineStatusEventList(List<PipelineStatusEventJson> pipelineStatusEventList) {
      this.pipelineStatusEventList = pipelineStatusEventList;
   }
}
