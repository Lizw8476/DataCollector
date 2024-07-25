package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.google.common.base.Supplier;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresWalRecordTransformer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.builder.BulkOperationRecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.builder.ChunkedOperationRecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.builder.OperationRecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.builder.TransactionRecordsBuilder;

import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import org.apache.commons.lang3.tuple.ImmutablePair;

public final class RecordBuilderMapper {
   private static final Map<ImmutablePair, Function<RecordBuilderSettings, RecordsBuilder>> recordBuildersMap;

   public static RecordsBuilder newBuilder(Wal2JsonFormatValues wal2JsoFormat, RecordContentsValues recordContents, Source.Context context, WalRecordFilter filter, PostgresWalRecordTransformer transformer, PrimaryKeyWarehouse primaryKeyWarehouse) {
      return (RecordsBuilder)((Function)recordBuildersMap.get(new ImmutablePair(wal2JsoFormat, recordContents))).apply(new RecordBuilderSettings(context, filter, transformer, primaryKeyWarehouse));
   }

   static {
      recordBuildersMap = Collections.unmodifiableMap(ImmutableMap.of(
              new ImmutablePair(Wal2JsonFormatValues.TRANSACTION, RecordContentsValues.TRANSACTION), TransactionRecordsBuilder::new, new ImmutablePair(Wal2JsonFormatValues.CHUNKED_TRANSACTION, RecordContentsValues.OPERATION), ChunkedOperationRecordsBuilder::new, new ImmutablePair(Wal2JsonFormatValues.TRANSACTION, RecordContentsValues.OPERATION), BulkOperationRecordsBuilder::new, new ImmutablePair(Wal2JsonFormatValues.OPERATION, RecordContentsValues.OPERATION), OperationRecordsBuilder::new));
   }
}
