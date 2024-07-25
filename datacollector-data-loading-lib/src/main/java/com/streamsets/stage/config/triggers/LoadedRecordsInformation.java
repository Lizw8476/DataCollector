package com.streamsets.stage.config.triggers;

public class LoadedRecordsInformation {
   public static final int UNKNOWN_NUM_RECORDS_LOADED = -1;
   private int numRecordsLoaded = -1;
   private RecordsLoadingState recordsLoadingState;
   private String additionalInformation;

   public LoadedRecordsInformation() {
      this.recordsLoadingState = RecordsLoadingState.UNKNOWN;
      this.additionalInformation = null;
   }

   public LoadedRecordsInformation(int numRecordsLoaded) {
      this.recordsLoadingState = RecordsLoadingState.UNKNOWN;
      this.additionalInformation = null;
      this.numRecordsLoaded = numRecordsLoaded;
   }

   public int getNumRecordsLoaded() {
      return this.numRecordsLoaded;
   }

   public void setNumRecordsLoaded(int numRecordsLoaded) {
      this.numRecordsLoaded = numRecordsLoaded;
   }

   public RecordsLoadingState getRecordsLoadingState() {
      return this.recordsLoadingState;
   }

   public void setRecordsLoadingState(RecordsLoadingState recordsLoadingState) {
      this.recordsLoadingState = recordsLoadingState;
   }

   public String getAdditionalInformation() {
      return this.additionalInformation;
   }

   public void setAdditionalInformation(String additionalInformation) {
      this.additionalInformation = additionalInformation;
   }
}
