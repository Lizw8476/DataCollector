package com.streamsets.pipeline.stage.devtest.replaying;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DSource;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "Dev Snapshot Replaying",
   description = "Play snapshots as source records",
   execution = {ExecutionMode.STANDALONE},
   icon = "dev.png",
   upgrader = SnapshotReplaySourceUpgrader.class,
   upgraderDef = "upgrader/SnapshotReplayDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht"
)
@ConfigGroups(SnapshotReplaySourceGroups.class)
public class SnapshotReplayDSource extends DSource {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Snapshot File Path",
      evaluation = Evaluation.IMPLICIT,
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "REPLAY"
   )
   public String snapshotFilePath;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Snapshot Stage Instance Name",
      description = "The stage instance name from which to build records (ex: DevRawDataSource_01).  Leave blank to simply use the first set of records in the snapshot file.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "REPLAY"
   )
   public String stageInstanceName;

   protected Source createSource() {
      return new SnapshotReplaySource(this.snapshotFilePath, this.stageInstanceName);
   }
}
