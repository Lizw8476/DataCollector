package com.streamsets.pipeline.lib.connection.cassandra;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CassandraConnectionGroups implements Label {
   CASSANDRA("Cassandra"),
   CREDENTIALS("Credentials"),
   TLS("TLS");

   private final String label;

   private CassandraConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CassandraConnectionGroups[] $values() {
      return new CassandraConnectionGroups[]{CASSANDRA, CREDENTIALS, TLS};
   }
}
