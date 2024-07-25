package com.streamsets.pipeline.stage.processor.fuzzy;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.List;

@ConfigGroups(Groups.class)
public class FuzzyFieldDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field Paths",
      description = "Field paths to match against desired field names up to 1 level deep.",
      displayPosition = 10,
      group = "FUZZY"
   )
   @FieldSelectorModel
   public List rootFieldPaths;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      defaultValue = "",
      label = "Desired Field Names",
      description = "Desired output fields are matched to all input fields.",
      displayPosition = 20,
      group = "FUZZY"
   )
   public List outputFieldNames;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "60",
      min = 0L,
      max = 100L,
      label = "Match Threshold",
      description = "Minimum match score to accept.",
      displayPosition = 30,
      group = "FUZZY"
   )
   public int matchThreshold;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Output All Candidates",
      description = "If checked, outputs all fields meeting the threshold, instead of only the best match.",
      displayPosition = 40,
      group = "FUZZY"
   )
   public boolean allCandidates;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      dependsOn = "allCandidates",
      triggeredByValue = {"false"},
      label = "In-place Replacement",
      description = "If checked, does not output candidate information, simply replaces the header in-place.",
      displayPosition = 50,
      group = "FUZZY"
   )
   public boolean inPlace;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Preserve Unmatched Fields",
      description = "If checked, preserves fields which did not match any desired field name.",
      displayPosition = 50,
      group = "FUZZY"
   )
   public boolean preserveUnmatchedFields;

   protected Processor createProcessor() {
      return new FuzzyFieldProcessor(this.rootFieldPaths, this.outputFieldNames, this.matchThreshold, this.allCandidates, this.inPlace, this.preserveUnmatchedFields);
   }
}
