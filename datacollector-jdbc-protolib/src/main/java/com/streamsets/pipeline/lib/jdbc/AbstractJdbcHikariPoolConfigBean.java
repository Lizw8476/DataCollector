package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.jdbc.connection.common.AbstractJdbcConnection;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;

public abstract class AbstractJdbcHikariPoolConfigBean extends HikariPoolConfigBean {
   protected abstract AbstractJdbcConnection getConnection();

   public String getConnectionString() {
      return this.getConnection().connectionString;
   }

   public DatabaseVendor getVendor() {
      return DatabaseVendor.forUrl(this.getConnection().connectionString);
   }

   public CredentialValue getUsername() {
      return this.getConnection().username;
   }

   public CredentialValue getPassword() {
      return this.getConnection().password;
   }

   public boolean useCredentials() {
      return this.getConnection().useCredentials;
   }
}
