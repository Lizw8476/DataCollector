package com.streamsets.pipeline.stage.destination.triggers;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.stage.destination.utils.SqlUtils;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.triggers.SqlIngestGenerator;

public class DatabricksCopyIntoGenerator extends SqlIngestGenerator {
   protected final TargetDataConfigs configs;
   protected final String stageUrl;

   public static Builder builder() {
      return new Builder();
   }

   public DatabricksCopyIntoGenerator(TargetDataConfigs configs, String stageUrl) {
      this.configs = configs;
      this.stageUrl = stageUrl;
   }

   public String createSqlTemplate(TableDef tableDef) {
      return SqlUtils.getCopyIntoQuery(this.configs, tableDef.getName(), tableDef, this.stageUrl, "%s");
   }

   public static class Builder {
      protected TargetDataConfigs configs;
      protected String stageUrl;

      public Builder setTargetDataConfigs(TargetDataConfigs configs) {
         this.configs = configs;
         return this;
      }

      public Builder setStageUrl(String stageUrl) {
         this.stageUrl = stageUrl;
         return this;
      }

      public DatabricksCopyIntoGenerator build() {
         Preconditions.checkNotNull(this.configs, "configs cannot be NULL");
         return new DatabricksCopyIntoGenerator(this.configs, this.stageUrl);
      }
   }
}
