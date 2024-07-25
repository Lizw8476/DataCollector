package com.streamsets.pipeline.stage.destination.datalake.gen2;

import com.streamsets.pipeline.stage.destination.hdfs.HdfsTarget;

public class DataLakeGen2Target extends HdfsTarget {
   public DataLakeGen2TargetConfigBean conf;

   public DataLakeGen2Target(DataLakeGen2TargetConfigBean hadoopDataLakeConfigBean) {
      super(hadoopDataLakeConfigBean);
      this.conf = hadoopDataLakeConfigBean;
   }
}
