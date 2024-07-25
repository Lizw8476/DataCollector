package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.StageException;

@FunctionalInterface
public interface JdbcTableCreator {
   boolean create(String var1, String var2) throws StageException;
}
