package com.streamsets.pipeline.lib.jdbc;

import software.aws.rds.jdbc.postgresql.Driver;

public class AuroraPostgresSQLDriverWrapper extends Driver {
   public boolean acceptsURL(String url) {
      return url.startsWith(ProxyDriverMap.AURORA_POSTGRES_SQL.getPrefix());
   }
}
