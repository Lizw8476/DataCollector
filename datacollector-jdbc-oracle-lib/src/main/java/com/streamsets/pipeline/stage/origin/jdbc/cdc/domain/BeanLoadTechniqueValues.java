package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.github.javafaker.Faker;
import com.streamsets.pipeline.api.Label;
import java.util.UUID;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.tuple.Pair;

public enum BeanLoadTechniqueValues implements Label {
   CONSTANT("Constant") {
      public Pair get(int seed) {
         return Pair.of("" + seed, "In a hole in the ground there lived a Hobbit.");
      }
   },
   RANDOM("Random") {
      public Pair get(int seed) {
         return Pair.of(UUID.randomUUID().toString(), RandomStringUtils.random(1024, true, true));
      }
   },
   FAKER("Faker") {
      public Pair get(int seed) {
         return Pair.of("" + seed, BeanLoadTechniqueValues.faker.lordOfTheRings().character());
      }
   };

   private static final Faker faker = new Faker();
   private final String label;

   public abstract Pair get(int var1);

   private BeanLoadTechniqueValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static BeanLoadTechniqueValues[] $values() {
      return new BeanLoadTechniqueValues[]{CONSTANT, RANDOM, FAKER};
   }

   // $FF: synthetic method
   BeanLoadTechniqueValues(String x2, Object x3) {
      this(x2);
   }
}
