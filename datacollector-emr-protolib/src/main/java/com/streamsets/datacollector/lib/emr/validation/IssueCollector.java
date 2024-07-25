package com.streamsets.datacollector.lib.emr.validation;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.common.emr.EMRClusterConnectionGroups;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class IssueCollector {
   private final Stage.Context context;
   private final List issues = new ArrayList();

   public IssueCollector(Stage.Context context) {
      this.context = context;
   }

   public boolean add(String configName, ErrorCode errorCode, Object... args) {
      return this.issues.add(this.context.createConfigIssue(EMRClusterConnectionGroups.EMR.name(), configName, errorCode, args));
   }

   public List getIssues() {
      return Collections.unmodifiableList(new ArrayList(this.issues));
   }
}
