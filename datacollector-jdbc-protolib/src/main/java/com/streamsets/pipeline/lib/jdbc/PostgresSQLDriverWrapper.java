package com.streamsets.pipeline.lib.jdbc;

import org.postgresql.Driver;

public class PostgresSQLDriverWrapper extends Driver {
   public boolean acceptsURL(String url) {
      return url.startsWith(ProxyDriverMap.POSTGRES_SQL.getPrefix()) && !url.startsWith(ProxyDriverMap.AURORA_POSTGRES_SQL.getPrefix());
   }
}
