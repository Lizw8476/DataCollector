package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.LogMinerPrimary;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.LogMinerStandby;
import java.util.function.Function;

public enum DatabaseRoleValues implements Label {
   PRIMARY("Primary", (wallet) -> {
      return new LogMinerPrimary(wallet.getRealm(), wallet.getEventHandler(), wallet.getDataHandler());
   }),
   STANDBY("Standby (Active Data Guard)", (wallet) -> {
      return new LogMinerStandby(wallet.getRealm(), wallet.getEventHandler(), wallet.getDataHandler());
   });

   private final String label;
   private final Function worker;

   private DatabaseRoleValues(String label, Function worker) {
      this.label = label;
      this.worker = worker;
   }

   public String getLabel() {
      return this.label;
   }

   public Function getWorker() {
      return this.worker;
   }

   // $FF: synthetic method
   private static DatabaseRoleValues[] $values() {
      return new DatabaseRoleValues[]{PRIMARY, STANDBY};
   }
}
