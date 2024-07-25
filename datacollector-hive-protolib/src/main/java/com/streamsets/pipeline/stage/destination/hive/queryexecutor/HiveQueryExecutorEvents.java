package com.streamsets.pipeline.stage.destination.hive.queryexecutor;

import com.streamsets.pipeline.lib.event.EventCreator;

public final class HiveQueryExecutorEvents {
   public static final String SUCCESSFUL_QUERY_EVENT = "successful-query";
   public static final String FAILED_QUERY_EVENT = "failed-query";
   public static final String QUERY_EVENT_FIELD = "query";
   public static final String UNEXECUTED_QUERIES_EVENT_FIELD = "unexecuted-queries";
   public static final EventCreator successfulQuery = (new EventCreator.Builder("successful-query", 1)).withRequiredField("query").build();
   public static final EventCreator failedQuery = (new EventCreator.Builder("failed-query", 1)).withRequiredField("query").withOptionalField("unexecuted-queries").build();
}
