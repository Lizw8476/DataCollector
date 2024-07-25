package com.streamsets.pipeline.stage.config;

import com.aerospike.client.policy.BatchWritePolicy;
import com.aerospike.client.policy.CommitLevel;
import com.aerospike.client.policy.GenerationPolicy;
import com.aerospike.client.policy.RecordExistsAction;
import com.aerospike.client.policy.WritePolicy;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class AerospikeClientWritePolicy {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "COMMIT_ALL",
      label = "Commit Level",
      description = "Desired consistency guarantee when committing a transaction on the server.",
      displayPosition = 10,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(AerospikeCommitLevelChooserValues.class)
   public AerospikeCommitLevel aerospikeCommitLevel;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Durable Delete",
      description = "Select to prevent deleted records from reappearing across cold starts.",
      displayPosition = 20,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   public boolean durableDelete;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "DEFAULT",
      label = "Expiration Mode",
      description = "Value to set as time-to-live (TTL) in each written record",
      displayPosition = 25,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(AerospikeExpirationModeChooserValue.class)
   public AerospikeExpirationMode expirationMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Record TTL",
      description = "Number of seconds before the Aerospike server removes the record",
      displayPosition = 30,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "expirationMode",
      triggeredByValue = {"EXPIRATION_TTL"}
   )
   public int ttl;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Generation Policy",
      description = "Required generation value (revision number) to write a record",
      displayPosition = 40,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(AerospikeGenerationPolicyChooserValue.class)
   public AerospikeGenerationPolicy generationPolicy;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Generation",
      description = "Expected generation. Generation is the number of times a record has been modified (including creation) on the server. If a write operation is creating a record, the expected generation would be 0. This field is only relevant when generationPolicy is not NONE.",
      displayPosition = 50,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "generationPolicy",
   triggeredByValues = {"EXPECT_GEN_EQUAL", "EXPECT_GEN_GT"}
)}
   )
   public int generation;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UPDATE",
      label = "Existing Record Action",
      description = "Action taken on records that already exist",
      displayPosition = 60,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(AerospikeRecordExistsActionChooserValues.class)
   public AerospikeRecordExistsAction recordExistsAction;

   public AerospikeClientWritePolicy() {
      this.aerospikeCommitLevel = AerospikeCommitLevel.COMMIT_ALL;
      this.durableDelete = false;
      this.expirationMode = AerospikeExpirationMode.DEFAULT;
      this.ttl = 10;
      this.generationPolicy = AerospikeGenerationPolicy.NONE;
      this.generation = 0;
      this.recordExistsAction = AerospikeRecordExistsAction.UPDATE;
   }

   public BatchWritePolicy getAerospikeBatchWritePolicy() {
      BatchWritePolicy batchWritePolicy = new BatchWritePolicy();
      batchWritePolicy.commitLevel = CommitLevel.valueOf(this.aerospikeCommitLevel.name());
      batchWritePolicy.durableDelete = this.durableDelete;
      batchWritePolicy.expiration = this.expirationMode.getTtlValue(this.ttl);
      batchWritePolicy.generation = this.generation;
      batchWritePolicy.generationPolicy = GenerationPolicy.valueOf(this.generationPolicy.name());
      batchWritePolicy.recordExistsAction = RecordExistsAction.valueOf(this.recordExistsAction.name());
      return batchWritePolicy;
   }

   public WritePolicy getAerospikeWritePolicy() {
      WritePolicy writePolicy = new WritePolicy();
      writePolicy.commitLevel = CommitLevel.valueOf(this.aerospikeCommitLevel.name());
      writePolicy.durableDelete = this.durableDelete;
      writePolicy.expiration = this.expirationMode.getTtlValue(this.ttl);
      writePolicy.generation = this.generation;
      writePolicy.generationPolicy = GenerationPolicy.valueOf(this.generationPolicy.name());
      writePolicy.recordExistsAction = RecordExistsAction.valueOf(this.recordExistsAction.name());
      return writePolicy;
   }
}
