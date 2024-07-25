package com.streamsets.pipeline.stage.devtest.replaying;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   REPLAY_01("Unable to load snapshot file from: {}"),
   REPLAY_02("Invalid data found in snapshot file ('{}'): {}"),
   REPLAY_03("Error loading snapshot data from '{}': {}"),
   REPLAY_04("Snapshot file not found at path: {}");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{REPLAY_01, REPLAY_02, REPLAY_03, REPLAY_04};
   }
}
