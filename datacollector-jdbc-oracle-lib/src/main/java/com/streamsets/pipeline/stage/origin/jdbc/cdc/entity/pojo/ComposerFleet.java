package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;

public class ComposerFleet {
   private boolean hasNotSupported = false;
   private boolean hasError = false;
   private StageError error = null;
   private ComposerVessel vesselReal;
   private ComposerVessel vesselVirtual;

   public void setVesselReal(ComposerVessel vesselReal) {
      this.vesselReal = vesselReal;
      this.classify(vesselReal);
   }

   public void setVesselVirtual(ComposerVessel vesselVirtual) {
      this.vesselVirtual = vesselVirtual;
      this.classify(vesselVirtual);
   }

   private void classify(ComposerVessel vessel) {
      if (vessel.hasNotSupported()) {
         this.setHasNotSupported(true);
      }

      if (vessel.hasError()) {
         this.setHasError(true);
      }

      if (vessel.getError() != null && this.getError() == null) {
         this.setError(vessel.getError());
      }

   }

   public boolean hasNotSupported() {
      return this.hasNotSupported;
   }

   public void setHasNotSupported(boolean hasNotSupported) {
      this.hasNotSupported = hasNotSupported;
   }

   public boolean hasError() {
      return this.hasError;
   }

   public void setHasError(boolean hasError) {
      this.hasError = hasError;
   }

   public StageError getError() {
      return this.error;
   }

   public void setError(StageError error) {
      this.error = error;
   }

   public ComposerVessel getVesselReal() {
      return this.vesselReal;
   }

   public ComposerVessel getVesselVirtual() {
      return this.vesselVirtual;
   }
}
