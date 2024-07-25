package com.streamsets.pipeline.stage.origin;

public enum ConnxQueries {
   CONNX_GET_VERSION("select convert(substr(connx_version,1,2), integer) majorver, convert(substr(connx_version,4,2),integer) as minorver, convert(substr(connx_version,7,5),integer) as buildnum"),
   CONNX_GET_GROUP("SELECT * FROM CONNXDataSync.datasync.Groups where GroupName = '%s'"),
   CONNX_GET_TRANSFORMS_IN_GROUP("SELECT TableName as TransformName FROM CONNXDataSync.datasync.Groups G, CONNXDataSync.datasync.tableList T, CONNXDataSync.datasync.GroupMembers M where M.GroupID = G.GroupID and T.Tableid = M.TableID and G.GroupName = '%s' and T.SynchronizationCategoryID = 1"),
   CONNX_GET_TRANSFORM("select * from CONNXDataSync.datasync.tablelist where SynchronizationCategoryID = 1 and tablename = '%s'"),
   CONNX_GET_CDC_CHANGES("select * from %s_xfrm_%s"),
   CONNX_CDC_FINALIZE("select create_crc_finalize('%s')"),
   CONNX_CDC_INIT("select create_crc_savepoint('%s', '%s')"),
   CONNX_CDC_INIT_NO_GROUP_SUPPORT("select create_crc_savepoint('%s')"),
   CONNX_REFRESH_CDD("select 0 {refreshcdd}");

   private final String query;

   private ConnxQueries(String querySQL) {
      this.query = querySQL;
   }

   public boolean equalsName(String otherQuery) {
      return this.query.equals(otherQuery);
   }

   public String toString() {
      return this.query;
   }

   public String getQuery(Object... args) {
      return String.format(this.query, args);
   }

   // $FF: synthetic method
   private static ConnxQueries[] $values() {
      return new ConnxQueries[]{CONNX_GET_VERSION, CONNX_GET_GROUP, CONNX_GET_TRANSFORMS_IN_GROUP, CONNX_GET_TRANSFORM, CONNX_GET_CDC_CHANGES, CONNX_CDC_FINALIZE, CONNX_CDC_INIT, CONNX_CDC_INIT_NO_GROUP_SUPPORT, CONNX_REFRESH_CDD};
   }
}
