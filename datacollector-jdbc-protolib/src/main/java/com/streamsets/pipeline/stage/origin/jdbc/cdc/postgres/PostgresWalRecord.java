package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordContentsValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.Wal2JsonFormatValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.WalRecord;
import java.nio.ByteBuffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PostgresWalRecord extends WalRecord {
   private static final Logger LOG = LoggerFactory.getLogger(PostgresWalRecord.class);

   public PostgresWalRecord(ByteBuffer buffer, PostgresLogSequenceNumberWrapper lsn, DecoderValues decoder, RecordContentsValues recordContents, Wal2JsonFormatValues wal2jsonFormat) {
      super(buffer, lsn, decoder, recordContents, wal2jsonFormat);
   }

   public PostgresWalRecord(PostgresWalRecord record, Field changes) {
      super(record, changes);
   }
}
