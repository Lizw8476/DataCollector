package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import com.streamsets.pipeline.lib.jdbc.parser.sql.LobType;
import com.streamsets.pipeline.lib.jdbc.parser.sql.MetaHeader;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCConstants;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.jetbrains.annotations.Nullable;

class LobFromFileGroup extends FutureGroup {
   List lobSegments = new ArrayList();
   String lobType;
   int maxLobSize;
   int nextContentIndex = 0;
   int totalCount = 0;

   public LobFromFileGroup(FutureWrapper firstSegmentWrapper, int maxLobSize) throws ExecutionException, InterruptedException, ParsingTimeoutException {
      this.maxLobSize = maxLobSize;

      Record firstSegment;
      try {
         firstSegment = (Record)firstSegmentWrapper.getFuture().get(10L, OracleCDCConstants.FUTURE_GET_TIMEOUT_UNIT);
      } catch (TimeoutException var6) {
         throw new ParsingTimeoutException(var6);
      }

      int lobOffset = Integer.parseInt(firstSegment.getHeader().getAttribute(MetaHeader.LOB_OFFSET_HEADER.string()));
      int lobLength = Integer.parseInt(firstSegment.getHeader().getAttribute(MetaHeader.LOB_LENGTH_HEADER.string()));
      this.lobType = firstSegment.getHeader().getAttribute(MetaHeader.LOB_TYPE_HEADER.string());
      this.totalCount = lobLength;
      this.nextContentIndex = lobOffset + lobLength;
      this.lobSegments.add(firstSegment);
   }

   private Record getBlobRecord() throws IOException {
      byte[] fullBlob = null;
      ByteArrayOutputStream lobContent = new ByteArrayOutputStream();
      String lobFieldPath = "/".concat(((Record)this.lobSegments.get(0)).getHeader().getAttribute(MetaHeader.LOB_COLUMN_HEADER.string()));
      if (this.maxLobSize <= 0 || this.totalCount <= this.maxLobSize) {
         for(Iterator var4 = this.lobSegments.iterator(); var4.hasNext(); fullBlob = lobContent.toByteArray()) {
            Record segment = (Record)var4.next();
            lobContent.write(segment.get(lobFieldPath).getValueAsByteArray());
         }
      }

      Record lastRecord = (Record)this.lobSegments.get(this.lobSegments.size() - 1);
      lastRecord.set(lobFieldPath, Field.create(fullBlob));
      return lastRecord;
   }

   public Record getClobRecord() {
      String fullClob = null;
      StringBuilder stringBuilder = new StringBuilder();
      String lobFieldPath = "/".concat(((Record)this.lobSegments.get(0)).getHeader().getAttribute(MetaHeader.LOB_COLUMN_HEADER.string()));
      if (this.maxLobSize <= 0 || this.totalCount <= this.maxLobSize) {
         Iterator var4 = this.lobSegments.iterator();

         while(var4.hasNext()) {
            Record segment = (Record)var4.next();
            String clobSegment = segment.get(lobFieldPath).getValueAsString();
            if (clobSegment.length() > 2) {
               stringBuilder.append(clobSegment.substring(1, clobSegment.length() - 1));
            } else {
               stringBuilder.append(clobSegment);
            }
         }

         fullClob = stringBuilder.toString();
      }

      Record lastRecord = (Record)this.lobSegments.get(this.lobSegments.size() - 1);
      lastRecord.set(lobFieldPath, Field.create(fullClob));
      return lastRecord;
   }

   public Record getRecord() throws ExecutionException, InterruptedException, IOException {
      Record record = null;
      if (!this.lobSegments.isEmpty()) {
         if (this.lobType.equals(LobType.BLOB.getName())) {
            record = this.getBlobRecord();
         } else {
            record = this.getClobRecord();
         }

         MetaHeader.removeFromHeader(record.getHeader());
      }

      return record;
   }

   public @Nullable FutureGroup join(FutureWrapper other) throws ExecutionException, InterruptedException, ParsingTimeoutException {
      FutureGroup result = this;
      if (other.getOpCode() == OracleCDCOperation.LOB_WRITE.getCode()) {
         Record newSegment;
         try {
            newSegment = (Record)other.getFuture().get(10L, OracleCDCConstants.FUTURE_GET_TIMEOUT_UNIT);
         } catch (TimeoutException var7) {
            throw new ParsingTimeoutException(var7);
         }

         String otherLobType = newSegment.getHeader().getAttribute(MetaHeader.LOB_TYPE_HEADER.string());
         int lobOffset = Integer.parseInt(newSegment.getHeader().getAttribute(MetaHeader.LOB_OFFSET_HEADER.string()));
         if (this.lobType.equals(otherLobType) && lobOffset == this.nextContentIndex) {
            int lobLength = Integer.parseInt(newSegment.getHeader().getAttribute(MetaHeader.LOB_LENGTH_HEADER.string()));
            this.lobSegments.add(newSegment);
            this.nextContentIndex = lobLength + lobOffset;
            this.totalCount += lobLength;
         } else {
            result = null;
         }
      } else {
         result = null;
      }

      return result;
   }
}
