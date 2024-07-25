package com.streamsets.pipeline.stage.lib.hive.cache;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.HiveQueryExecutor;
import org.apache.commons.lang3.tuple.Pair;

public class TBLPropertiesInfoCacheSupport implements HMSCacheSupport {
   public TBLPropertiesInfoCacheLoader newHMSCacheLoader(HiveQueryExecutor executor) {
      return new TBLPropertiesInfoCacheLoader(executor);
   }

   public class TBLPropertiesInfoCacheLoader extends HMSCacheSupport.HMSCacheLoader {
      protected TBLPropertiesInfoCacheLoader(HiveQueryExecutor executor) {
         super(executor);
      }

      protected TBLPropertiesInfo loadHMSCacheInfo(String qualifiedTableName) throws StageException {
         String serdeLibrary = this.executor.executeDescFormattedExtractSerdeLibrary(qualifiedTableName);
         Pair externalAvro = this.executor.executeShowTBLPropertiesQuery(qualifiedTableName);
         return new TBLPropertiesInfo(new TBLProperties((Boolean)externalAvro.getLeft(), (Boolean)externalAvro.getRight(), serdeLibrary));
      }
   }

   public static class TBLPropertiesInfo extends HMSCacheSupport.HMSCacheInfo {
      public TBLPropertiesInfo(TBLProperties tblProperties) {
         super(tblProperties);
      }

      public boolean isExternal() {
         return ((TBLProperties)this.state).isExternal();
      }

      public boolean isStoredAsAvro() {
         return ((TBLProperties)this.state).isStoredAsAvro();
      }

      public String getSerdeLibrary() {
         return ((TBLProperties)this.state).getSerdeLibrary();
      }

      TBLProperties getDiff(TBLProperties anotherState) throws StageException {
         throw new StageException(Errors.HIVE_01, new Object[]{anotherState, "Invalid operation"});
      }

      void updateState(TBLProperties newState) throws StageException {
         throw new StageException(Errors.HIVE_01, new Object[]{newState, "Invalid operation"});
      }
   }

   public static class TBLProperties {
      private boolean isExternal;
      private boolean storedAsAvro;
      String serdeLibrary;

      public TBLProperties(boolean isExternal, boolean storedAsAvro, String serdeLibrary) {
         this.isExternal = isExternal;
         this.storedAsAvro = storedAsAvro;
         this.serdeLibrary = serdeLibrary;
      }

      public boolean isExternal() {
         return this.isExternal;
      }

      public boolean isStoredAsAvro() {
         return this.storedAsAvro;
      }

      public String getSerdeLibrary() {
         return this.serdeLibrary;
      }

      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            TBLProperties that = (TBLProperties)o;
            if (this.isExternal != that.isExternal) {
               return false;
            } else if (this.storedAsAvro != that.storedAsAvro) {
               return false;
            } else {
               return this.serdeLibrary != null ? this.serdeLibrary.equals(that.serdeLibrary) : that.serdeLibrary == null;
            }
         } else {
            return false;
         }
      }

      public int hashCode() {
         int result = this.isExternal ? 1 : 0;
         result = 31 * result + (this.storedAsAvro ? 1 : 0);
         result = 31 * result + (this.serdeLibrary != null ? this.serdeLibrary.hashCode() : 0);
         return result;
      }
   }
}
