package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.Label;
import org.apache.pulsar.client.api.HashingScheme;

public enum PulsarHashingScheme implements Label {
   JAVA_STRING_HASH("Java String", HashingScheme.JavaStringHash),
   MUMUR3_32HASH("Murmur 3 32bits", HashingScheme.Murmur3_32Hash);

   private final String label;
   private final HashingScheme hashingScheme;

   private PulsarHashingScheme(String label, HashingScheme hashingScheme) {
      this.label = label;
      this.hashingScheme = hashingScheme;
   }

   public String getLabel() {
      return this.label;
   }

   public HashingScheme getHashingScheme() {
      return this.hashingScheme;
   }

   // $FF: synthetic method
   private static PulsarHashingScheme[] $values() {
      return new PulsarHashingScheme[]{JAVA_STRING_HASH, MUMUR3_32HASH};
   }
}
