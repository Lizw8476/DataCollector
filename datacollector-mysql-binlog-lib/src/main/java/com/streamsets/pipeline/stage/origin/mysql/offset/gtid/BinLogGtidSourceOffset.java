package com.streamsets.pipeline.stage.origin.mysql.offset.gtid;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.shyiko.mysql.binlog.BinaryLogClient;
import com.google.common.base.Throwables;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class BinLogGtidSourceOffset implements SourceOffset {
   private static final ObjectMapper mapper = new ObjectMapper();
   @JsonProperty
   private final String gtidSet;
   @JsonProperty
   private final Map incompleteTransactions;
   @JsonIgnore
   private transient String gtid;
   @JsonIgnore
   private transient long seqNo;

   public BinLogGtidSourceOffset(String gtidSet) {
      this(gtidSet, Collections.emptyMap());
   }

   @JsonCreator
   public BinLogGtidSourceOffset(@JsonProperty("gtidSet") String gtidSet, @JsonProperty("incompleteTransactions") Map<String, Long> incompleteTransactions) {
      this.gtidSet = gtidSet;
      this.incompleteTransactions = incompleteTransactions;
   }

   public String format() {
      try {
         return mapper.writeValueAsString(this);
      } catch (JsonProcessingException var2) {
         throw Throwables.propagate(var2);
      }
   }

   public void positionClient(BinaryLogClient client) {
      client.setGtidSet(this.gtidSet);
   }

   public BinLogGtidSourceOffset withIncompleteTransaction(String gtid, long seqNo) {
      BinLogGtidSourceOffset off = new BinLogGtidSourceOffset(this.gtidSet, new HashMap(this.incompleteTransactions));
      off.incompleteTransactions.put(gtid, seqNo);
      off.gtid = gtid;
      off.seqNo = seqNo;
      return off;
   }

   public BinLogGtidSourceOffset finishTransaction(String gtid) {
      BinLogGtidSourceOffset off = new BinLogGtidSourceOffset(this.gtidSet, new HashMap(this.incompleteTransactions));
      off.gtid = gtid;
      off.seqNo = this.seqNo;
      off.incompleteTransactions.remove(gtid);
      return off;
   }

   public BinLogGtidSourceOffset withGtidSet(String gtidSet) {
      BinLogGtidSourceOffset off = new BinLogGtidSourceOffset(gtidSet, this.incompleteTransactions);
      off.gtid = this.gtid;
      off.seqNo = this.seqNo;
      return off;
   }

   @JsonIgnore
   public String getGtid() {
      return this.gtid;
   }

   @JsonIgnore
   public long getSeqNo() {
      return this.seqNo;
   }

   public boolean incompleteTransactionsContain(String gtid, long seqNo) {
      Long s = (Long)this.incompleteTransactions.get(gtid);
      return s != null && s >= seqNo;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         BinLogGtidSourceOffset that = (BinLogGtidSourceOffset)o;
         if (this.gtidSet != null) {
            if (this.gtidSet.equals(that.gtidSet)) {
               return this.incompleteTransactions != null ? this.incompleteTransactions.equals(that.incompleteTransactions) : that.incompleteTransactions == null;
            }
         } else if (that.gtidSet == null) {
            return this.incompleteTransactions != null ? this.incompleteTransactions.equals(that.incompleteTransactions) : that.incompleteTransactions == null;
         }

         return false;
      } else {
         return false;
      }
   }

   public int hashCode() {
      int result = this.gtidSet != null ? this.gtidSet.hashCode() : 0;
      result = 31 * result + (this.incompleteTransactions != null ? this.incompleteTransactions.hashCode() : 0);
      return result;
   }

   public String toString() {
      return this.format();
   }

   public static BinLogGtidSourceOffset parse(String offset) {
      if (offset.trim().startsWith("{")) {
         try {
            return (BinLogGtidSourceOffset)mapper.readValue(offset, BinLogGtidSourceOffset.class);
         } catch (IOException var2) {
            throw Throwables.propagate(var2);
         }
      } else {
         return new BinLogGtidSourceOffset(offset);
      }
   }
}
