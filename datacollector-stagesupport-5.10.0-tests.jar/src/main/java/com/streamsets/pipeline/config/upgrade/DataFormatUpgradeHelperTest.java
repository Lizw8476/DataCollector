package com.streamsets.pipeline.config.upgrade;

import com.streamsets.pipeline.api.Config;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.Assert;
import org.junit.Test;

public class DataFormatUpgradeHelperTest {
   private static final String prefix = "conf.dataFormatConfig";

   @Test
   public void upgradeAvroParserWithSchemaRegistrySupport() throws Exception {
      List configs = new ArrayList();
      configs.add(new Config("conf.dataFormatConfig.schemaInMessage", true));
      configs.add(new Config("conf.dataFormatConfig.avroSchema", ""));
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
      Assert.assertEquals(6L, (long)configs.size());
      Assert.assertEquals("SOURCE", ((Config)DataFormatUpgradeHelper.findByName(configs, "avroSchemaSource").get()).getValue());
      this.checkStringConfig(configs, "avroSchema");
      this.checkConfig(configs, "schemaLookupMode", String.class);
      this.checkListConfig(configs, "schemaRegistryUrls");
      this.checkStringConfig(configs, "subject");
      this.checkConfig(configs, "schemaId", Integer.class);
   }

   @Test
   public void upgradeAvroParserWithSchemaRegistrySupportWithoutSchemaInMessage() throws Exception {
      List configs = new ArrayList();
      configs.add(new Config("conf.dataFormatConfigavroSchema", ""));
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
      Assert.assertEquals("SOURCE", ((Config)DataFormatUpgradeHelper.findByName(configs, "avroSchemaSource").get()).getValue());
   }

   @Test
   public void upgradeAvroParserWithSchemaRegistrySupportWithSchemaInMessageSetToFalse() throws Exception {
      List configs = new ArrayList();
      configs.add(new Config("conf.dataFormatConfig.avroSchemaInHeader", false));
      configs.add(new Config("conf.dataFormatConfig.avroSchema", ""));
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
      Assert.assertEquals("SOURCE", ((Config)DataFormatUpgradeHelper.findByName(configs, "avroSchemaSource").get()).getValue());
   }

   @Test
   public void upgradeAvroGeneratorWithSchemaRegistrySupport() throws Exception {
      List configs = new ArrayList();
      configs.add(new Config("conf.dataFormatConfig.avroSchemaInHeader", true));
      configs.add(new Config("conf.dataFormatConfig.avroSchema", ""));
      configs.add(new Config("conf.dataFormatConfig.includeSchema", false));
      configs.add(new Config("conf.dataFormatConfig.avroCompression", "NULL"));
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
      Assert.assertEquals(11L, (long)configs.size());
      Assert.assertEquals("HEADER", ((Config)DataFormatUpgradeHelper.findByName(configs, "avroSchemaSource").get()).getValue());
      this.checkStringConfig(configs, "avroSchema");
      this.checkConfig(configs, "schemaLookupMode", String.class);
      this.checkListConfig(configs, "schemaRegistryUrls");
      this.checkListConfig(configs, "schemaRegistryUrlsForRegistration");
      this.checkStringConfig(configs, "subject");
      this.checkStringConfig(configs, "subjectToRegister");
      this.checkConfig(configs, "schemaId", Integer.class);
      this.checkBooleanConfig(configs, "includeSchema");
      this.checkBooleanConfig(configs, "registerSchema");
   }

   @Test
   public void upgradeAvroGeneratorWithSchemaRegistrySupportWithoutSchemaInMessage() throws Exception {
      List configs = new ArrayList();
      configs.add(new Config("conf.dataFormatConfigavroSchema", ""));
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
      Assert.assertEquals("INLINE", ((Config)DataFormatUpgradeHelper.findByName(configs, "avroSchemaSource").get()).getValue());
   }

   @Test
   public void upgradeAvroGeneratorWithSchemaRegistrySupportWithSchemaInMessageSetToFalse() throws Exception {
      List configs = new ArrayList();
      configs.add(new Config("conf.dataFormatConfig.avroSchemaInHeader", false));
      configs.add(new Config("conf.dataFormatConfig.avroSchema", ""));
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
      Assert.assertEquals("INLINE", ((Config)DataFormatUpgradeHelper.findByName(configs, "avroSchemaSource").get()).getValue());
   }

   private void checkConfig(List configs, String name, Class type) {
      Optional config = DataFormatUpgradeHelper.findByName(configs, name);
      Assert.assertTrue(config.isPresent());
      Assert.assertTrue(type.isInstance(((Config)config.get()).getValue()));
   }

   private void checkStringConfig(List configs, String name) {
      this.checkConfig(configs, name, String.class);
   }

   private void checkListConfig(List configs, String name) {
      this.checkConfig(configs, name, List.class);
   }

   private void checkBooleanConfig(List configs, String name) {
      this.checkConfig(configs, name, Boolean.class);
   }
}
