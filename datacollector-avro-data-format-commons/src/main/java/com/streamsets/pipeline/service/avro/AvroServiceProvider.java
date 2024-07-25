package com.streamsets.pipeline.service.avro;

import com.streamsets.cluster.pipeline.lib.util.AvroTypeUtil;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import org.apache.maven.artifact.versioning.ComparableVersion;

public interface AvroServiceProvider {
   AvroTypeUtil clusterAvroTypeUtil = new AvroTypeUtil();
   com.streamsets.noncluster.pipeline.lib.util.AvroTypeUtil nonClusterAvroTypeUtil = new com.streamsets.noncluster.pipeline.lib.util.AvroTypeUtil();
   ComparableVersion MAX_CLUSTER_AVRO_VERSION = new ComparableVersion("1.8.3");

   static AvroTypeUtilInterface getAvroTypeUtil(String avroVersion) {
      ComparableVersion comparableAvroVersion = new ComparableVersion(avroVersion);
      return (AvroTypeUtilInterface)(comparableAvroVersion.compareTo(MAX_CLUSTER_AVRO_VERSION) > 0 ? nonClusterAvroTypeUtil : clusterAvroTypeUtil);
   }
}
