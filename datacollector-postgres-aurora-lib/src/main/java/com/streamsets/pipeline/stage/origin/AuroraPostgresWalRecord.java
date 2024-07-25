package com.streamsets.pipeline.stage.origin;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.DecoderValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordContentsValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.Wal2JsonFormatValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.WalRecord;
import java.nio.ByteBuffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AuroraPostgresWalRecord extends WalRecord {
   private static final Logger LOG = LoggerFactory.getLogger(AuroraPostgresWalRecord.class);

   public AuroraPostgresWalRecord(ByteBuffer buffer, AuroraPostgresLogSequenceNumberWrapper lsn, DecoderValues decoder, RecordContentsValues recordContents, Wal2JsonFormatValues wal2jsonFormat) {
      super(buffer, lsn, decoder, recordContents, wal2jsonFormat);
   }

   public AuroraPostgresWalRecord(AuroraPostgresWalRecord record, Field changes) {
      super(record, changes);
   }
}
