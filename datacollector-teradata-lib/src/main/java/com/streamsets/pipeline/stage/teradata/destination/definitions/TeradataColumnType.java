package com.streamsets.pipeline.stage.teradata.destination.definitions;

import com.streamsets.stage.config.definitions.ColumnType;

public enum TeradataColumnType implements ColumnType {
   AT,
   BF,
   BO,
   BV,
   CF,
   CO,
   CV,
   D,
   DA,
   DH,
   DM,
   DS,
   DY,
   F,
   HM,
   HS,
   HR,
   I,
   I1,
   I2,
   I8,
   MI,
   MO,
   MS,
   N,
   SC,
   SZ,
   TS,
   TZ,
   YM,
   YR;

   public static TeradataColumnType parse(String name) {
      try {
         return valueOf(name);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   // $FF: synthetic method
   private static TeradataColumnType[] $values() {
      return new TeradataColumnType[]{AT, BF, BO, BV, CF, CO, CV, D, DA, DH, DM, DS, DY, F, HM, HS, HR, I, I1, I2, I8, MI, MO, MS, N, SC, SZ, TS, TZ, YM, YR};
   }
}
