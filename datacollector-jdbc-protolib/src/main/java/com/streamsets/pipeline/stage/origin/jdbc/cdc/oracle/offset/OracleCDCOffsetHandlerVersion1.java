package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.offset;

import com.google.common.base.Joiner;
import com.google.common.collect.Iterators;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetException;
import com.streamsets.pipeline.lib.offset.OffsetHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCOffsetError;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class OracleCDCOffsetHandlerVersion1 implements OffsetHandler {
   @Override
   public Offset upgrade(Offset sourceOffsetEntity, Map mappingParameters) {
      return sourceOffsetEntity;
   }

   public OracleCDCOffsetVersion1 deserializeLegacy(String offsetString, Map mappingParameters) throws OffsetException {
      OracleCDCOffsetVersion1 offsetEntity = new OracleCDCOffsetVersion1();

      try {
         if (offsetString != null && offsetString.equals("NULL")) {
            offsetEntity.invalidate();
         } else if (!StringUtils.isBlank(offsetString)) {
            ZoneId zoneId = (ZoneId)mappingParameters.get("zoneId");
            Iterator tokens = Iterators.forArray(offsetString.split("::"));
            offsetEntity.setVersion((String)tokens.next());
            offsetEntity.setTimestamp(offsetEntity.getVersion().equals("v3") ? LocalDateTime.ofInstant(Instant.ofEpochSecond(Long.parseLong((String)tokens.next())), zoneId) : null);
            offsetEntity.setScn((String)tokens.next());
            offsetEntity.setSequence(Integer.parseInt((String)tokens.next()));
            if (tokens.hasNext()) {
               offsetEntity.setTxnId((String)tokens.next());
            } else {
               offsetEntity.setTxnId("");
            }
         }

         return offsetEntity;
      } catch (Exception var6) {
         throw new OffsetException(new StageException(OracleCDCOffsetError.ORACLE_CDC_OFFSET_01, new Object[]{offsetString, mappingParameters == null ? null : mappingParameters.toString()}));
      }
   }

   public String serializeLegacy(OracleCDCOffsetVersion1 offsetEntity, Map mappingParameters) throws OffsetException {
      try {
         ZoneId zoneId = (ZoneId)mappingParameters.get("zoneId");
         List tokens = new ArrayList();
         tokens.add(offsetEntity.getVersion());
         if (offsetEntity.getVersion().equals("v3")) {
            tokens.add(String.valueOf(offsetEntity.getTimestamp().atZone(zoneId).toEpochSecond()));
         }

         tokens.add(offsetEntity.getScn());
         tokens.add(String.valueOf(offsetEntity.getSequence()));
         if (StringUtils.isNotEmpty(offsetEntity.getTxnId())) {
            tokens.add(offsetEntity.getTxnId());
         }

         return Joiner.on("::").join(tokens);
      } catch (Exception var5) {
         throw new OffsetException(new StageException(OracleCDCOffsetError.ORACLE_CDC_OFFSET_02, new Object[]{offsetEntity, mappingParameters == null ? null : mappingParameters.toString()}));
      }
   }
}
