package com.streamsets.pipeline.stage.destination.datalake.gen2;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.conf.DataLakeGen2BaseConfig;
import com.streamsets.pipeline.stage.destination.hdfs.HdfsTargetConfigBean;
import java.util.List;

public class DataLakeGen2TargetConfigBean extends HdfsTargetConfigBean {
   @ConfigDefBean
   public DataLakeGen2BaseConfig dataLakeConfig;

   public void init(Stage.Context context, List issues) {
      this.dataLakeConfig.init(this, context, issues);
      super.init(context, issues);
   }
}
