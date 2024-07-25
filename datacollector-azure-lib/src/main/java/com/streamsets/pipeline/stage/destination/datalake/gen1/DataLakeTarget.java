package com.streamsets.pipeline.stage.destination.datalake.gen1;

import com.streamsets.pipeline.stage.destination.hdfs.HdfsTarget;

public class DataLakeTarget extends HdfsTarget {
   public DataLakeTargetConfig dataLakeConfig;

   public DataLakeTarget(DataLakeTargetConfig dataLakeSourceConfigBean) {
      super(dataLakeSourceConfigBean);
      this.dataLakeConfig = dataLakeSourceConfigBean;
   }
}
