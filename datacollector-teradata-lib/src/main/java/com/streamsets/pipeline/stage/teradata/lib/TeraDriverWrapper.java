package com.streamsets.pipeline.stage.teradata.lib;

import com.teradata.jdbc.TeraDriver;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

public class TeraDriverWrapper extends TeraDriver {
   public Connection connect(String url, Properties properties) throws SQLException {
      return new TeradataConnectionWrapper(super.connect(url, properties));
   }

   public boolean acceptsURL(String url) {
      return url != null && url.startsWith("jdbc:teradata:");
   }
}
