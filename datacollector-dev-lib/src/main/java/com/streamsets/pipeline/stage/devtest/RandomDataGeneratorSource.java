package com.streamsets.pipeline.stage.devtest;

import com.codahale.metrics.Timer;
import com.github.javafaker.Faker;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueList;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueString;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GenerateResourceBundle
@StageDef(
   version = 6,
   label = "Dev Data Generator",
   description = "Generates records with the specified field names based on the selected data type. For development only.",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   icon = "dev.png",
   producesEvents = true,
   recordsByRef = true,
   upgraderDef = "upgrader/RandomDataGeneratorSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht"
)
@ConfigGroups(RandomDataGeneratorGroups.class)
public class RandomDataGeneratorSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(RandomDataGeneratorSource.class);
   private final int EVENT_VERSION = 1;
   private final ThreadLocal faker = ThreadLocal.withInitial(Faker::new);
   private final List tzValues = new ArrayList(ZoneId.getAvailableZoneIds());
   private final Random random = new Random();
   @ConfigDef(
      label = "Fields to Generate",
      required = false,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      defaultValue = "",
      description = "Fields to generate of the indicated type",
      displayMode = DisplayMode.BASIC,
      group = "DATA_GENERATOR"
   )
   @ListBeanModel
   public List dataGenConfigs;
   @ConfigDef(
      label = "Root Field Type",
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      defaultValue = "MAP",
      description = "Field Type for root object",
      displayMode = DisplayMode.ADVANCED,
      group = "DATA_GENERATOR"
   )
   @ValueChooserModel(RootTypeChooserValueProvider.class)
   public RootType rootFieldType;
   @ConfigDef(
      required = false,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MAP,
      label = "Header Attributes",
      description = "Attributes to be put in the generated record header",
      displayMode = DisplayMode.BASIC,
      group = "DATA_GENERATOR"
   )
   public Map<String, String> headerAttributes;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.NUMBER,
      defaultValue = "1000",
      label = "Delay Between Batches",
      description = "Milliseconds to wait before sending the next batch",
      min = 0L,
      max = 2147483647L,
      displayMode = DisplayMode.ADVANCED,
      group = "DATA_GENERATOR"
   )
   public int delay;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.NUMBER,
      defaultValue = "0",
      label = "Records to be Generated",
      description = "Number of records to be generated. 0 means infinite",
      min = 0L,
      max = 2147483647L,
      displayMode = DisplayMode.ADVANCED,
      group = "DATA_GENERATOR"
   )
   public int numberOfRecords;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.NUMBER,
      defaultValue = "1000",
      label = "Batch Size",
      description = "Number of records that will be generated for single batch.",
      min = 1L,
      max = 2147483647L,
      displayMode = DisplayMode.ADVANCED,
      group = "DATA_GENERATOR"
   )
   public int batchSize;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of concurrent threads that will be generating data in parallel.",
      min = 1L,
      max = 2147483647L,
      displayMode = DisplayMode.ADVANCED,
      group = "DATA_GENERATOR"
   )
   public int numThreads;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.STRING,
      defaultValue = "generated-event",
      label = "Event Name",
      description = "Name of event that should be used when generating events.",
      displayMode = DisplayMode.ADVANCED,
      group = "DATA_GENERATOR"
   )
   public String eventName;
   private long counter;
   private int maxBatchSize;
   private Timer dataGeneratorTimer;

   protected List init() {
      this.counter = 0L;
      LineageEvent event = ((PushSource.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.DEVDATA.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, ((PushSource.Context)this.getContext()).getStageInfo().getName());
      List columnsList = new ArrayList();
      List names = new ArrayList();
      Iterator var4 = this.dataGenConfigs.iterator();

      while(var4.hasNext()) {
         DataGeneratorConfig con = (DataGeneratorConfig)var4.next();
         String name = con.field.isEmpty() ? "<empty field name>" : con.field;
         names.add(name);
         Map prop = new HashMap();
         prop.put(LineageEventKeyType.FIELD_NAME.getLabel(), new ExtendedPropertyValueString(name));
         prop.put(LineageEventKeyType.FIELD_TYPE.getLabel(), new ExtendedPropertyValueString(con.type.name()));
         columnsList.add(prop);
      }

      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, names.isEmpty() ? "No fields" : String.join(", ", names));
      Map extendedProperties = new HashMap();
      extendedProperties.put(LineageEventKeyType.FIELDS.getLabel(), new ExtendedPropertyValueList(columnsList));
      event.setExtendedProperties(extendedProperties);
      ((PushSource.Context)this.getContext()).publishLineageEvent(event);
      this.dataGeneratorTimer = ((PushSource.Context)this.getContext()).createTimer("Data Generator");
      return super.init();
   }

   public int getNumberOfThreads() {
      return this.numThreads;
   }

   public void produce(Map offsets, int maxBatchSize) throws StageException {
      this.maxBatchSize = Math.min(maxBatchSize, this.batchSize);
      ExecutorService executor = Executors.newFixedThreadPool(this.numThreads);
      List futures = new ArrayList(this.numThreads);
      StageException propagateException = null;

      try {
         int totalFullBatches = this.numberOfRecords / this.maxBatchSize;
         int recordsPerThread = totalFullBatches / this.numThreads * this.maxBatchSize;
         int remainingFullBatches = totalFullBatches % this.numThreads;
         int remainingRecords = this.numberOfRecords % this.maxBatchSize;

         for(int i = 0; i < this.numThreads; ++i) {
            int threadRecords = recordsPerThread;
            if (remainingFullBatches-- > 0) {
               threadRecords = recordsPerThread + this.maxBatchSize;
            }

            if (i == 0) {
               threadRecords += remainingRecords;
            }

            if (threadRecords == 0 && this.numberOfRecords > 0) {
               break;
            }

            Future future = executor.submit(new GeneratorRunnable(i, threadRecords));
            futures.add(future);
         }

         Iterator var18 = futures.iterator();

         while(var18.hasNext()) {
            Future f = (Future)var18.next();

            try {
               f.get();
            } catch (ExecutionException | InterruptedException var16) {
               LOG.error("Interrupted data generation thread", var16);
               if (propagateException == null) {
                  propagateException = new StageException(Errors.DEV_001, new Object[]{var16.toString(), var16});
               }
            }
         }
      } finally {
         LOG.info("Shutting down executor service");
         executor.shutdownNow();
      }

      if (propagateException != null) {
         throw propagateException;
      }
   }

   private void createRecord(int threadId, int batchOffset, BatchContext batchContext) {
      LinkedHashMap map = new LinkedHashMap();

      DataGeneratorConfig dataGeneratorConfig;
      Field field;
      for(Iterator var5 = this.dataGenConfigs.iterator(); var5.hasNext(); map.put(dataGeneratorConfig.field, field)) {
         dataGeneratorConfig = (DataGeneratorConfig)var5.next();
         field = this.generateRandomData(dataGeneratorConfig);
         Map fieldAttributes = dataGeneratorConfig.fieldAttributes;
         if (fieldAttributes != null && !fieldAttributes.isEmpty()) {
            field.setAttributes(fieldAttributes);
         }
      }

      Record record = ((PushSource.Context)this.getContext()).createRecord("random:" + threadId + ":" + batchOffset);
      this.fillRecord(record, map);
      batchContext.getBatchMaker().addRecord(record, new String[0]);
      String recordSourceId = Utils.format("event:{}:{}:{}", new Object[]{this.eventName, 1, batchOffset});
      EventRecord event = ((PushSource.Context)this.getContext()).createEventRecord(this.eventName, 1, recordSourceId);
      this.fillRecord(event, map);
      batchContext.toEvent(event);
   }

   private void fillRecord(Record record, LinkedHashMap map) {
      if (this.headerAttributes != null && !this.headerAttributes.isEmpty()) {
         Iterator var3 = this.headerAttributes.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry e = (Map.Entry)var3.next();
            record.getHeader().setAttribute((String)e.getKey(), (String)e.getValue());
         }
      }

      switch (this.rootFieldType) {
         case MAP:
            record.set(Field.create(map));
            break;
         case LIST_MAP:
            record.set(Field.createListMap(map));
      }

   }

   private Field generateRandomData(DataGeneratorConfig config) {
      switch (config.type) {
         case BOOLEAN:
            return Field.create(com.streamsets.pipeline.api.Field.Type.BOOLEAN, this.random.nextBoolean());
         case DATE:
            return Field.create(com.streamsets.pipeline.api.Field.Type.DATE, this.getRandomDate());
         case DATETIME:
            return Field.create(com.streamsets.pipeline.api.Field.Type.DATETIME, this.getRandomDateTime());
         case TIME:
            return Field.create(com.streamsets.pipeline.api.Field.Type.TIME, this.getRandomTime());
         case DOUBLE:
            return Field.create(com.streamsets.pipeline.api.Field.Type.DOUBLE, this.random.nextDouble());
         case FLOAT:
            return Field.create(com.streamsets.pipeline.api.Field.Type.FLOAT, this.random.nextFloat());
         case INTEGER:
            return Field.create(com.streamsets.pipeline.api.Field.Type.INTEGER, this.random.nextInt());
         case LONG:
            return Field.create(com.streamsets.pipeline.api.Field.Type.LONG, this.random.nextLong());
         case STRING:
            return Field.create(com.streamsets.pipeline.api.Field.Type.STRING, UUID.randomUUID().toString());
         case DECIMAL:
            BigDecimal decimal = new BigDecimal(BigInteger.valueOf(this.random.nextLong() % (long)Math.pow(10.0, (double)config.precision)), config.scale);
            Field decimalField = Field.create(com.streamsets.pipeline.api.Field.Type.DECIMAL, decimal);
            decimalField.setAttribute("scale", String.valueOf(config.scale));
            decimalField.setAttribute("precision", String.valueOf(config.precision));
            return decimalField;
         case BYTE_ARRAY:
            return Field.create(com.streamsets.pipeline.api.Field.Type.BYTE_ARRAY, "StreamSets Inc, San Francisco".getBytes(StandardCharsets.UTF_8));
         case LONG_SEQUENCE:
            return Field.create(com.streamsets.pipeline.api.Field.Type.LONG, Long.valueOf((long)(this.counter++)));
         case ZONED_DATETIME:
            return Field.create(com.streamsets.pipeline.api.Field.Type.ZONED_DATETIME, this.getRandomZonedDateTime());
         case ADDRESS_FULL_ADDRESS:
            return Field.create(((Faker)this.faker.get()).address().fullAddress());
         case ADDRESS_BUILDING_NUMBER:
            return Field.create(((Faker)this.faker.get()).address().buildingNumber());
         case ADDRESS_STREET_ADDRESS:
            return Field.create(((Faker)this.faker.get()).address().streetAddress());
         case ADDRESS_CITY:
            return Field.create(((Faker)this.faker.get()).address().city());
         case ADDRESS_STATE:
            return Field.create(((Faker)this.faker.get()).address().state());
         case ADDRESS_COUNTRY:
            return Field.create(((Faker)this.faker.get()).address().country());
         case ADDRESS_LATITUDE:
            return Field.create(((Faker)this.faker.get()).address().latitude());
         case ADDRESS_LONGITUDE:
            return Field.create(((Faker)this.faker.get()).address().longitude());
         case APP_NAME:
            return Field.create(((Faker)this.faker.get()).app().name());
         case APP_AUTHOR:
            return Field.create(((Faker)this.faker.get()).app().author());
         case APP_VERSION:
            return Field.create(((Faker)this.faker.get()).app().version());
         case ARTIST_NAME:
            return Field.create(((Faker)this.faker.get()).artist().name());
         case BOOK_TITLE:
            return Field.create(((Faker)this.faker.get()).book().title());
         case BOOK_AUTHOR:
            return Field.create(((Faker)this.faker.get()).book().author());
         case BOOK_GENRE:
            return Field.create(((Faker)this.faker.get()).book().genre());
         case BOOK_PUBLISHER:
            return Field.create(((Faker)this.faker.get()).book().publisher());
         case BUSINESS_CREDIT_CARD_NUMBER:
            return Field.create(((Faker)this.faker.get()).business().creditCardNumber());
         case BUSINESS_CREDIT_CARD_EXPIRY:
            return Field.create(((Faker)this.faker.get()).business().creditCardExpiry());
         case BUSINESS_CREDIT_CARD_TYPE:
            return Field.create(((Faker)this.faker.get()).business().creditCardType());
         case CAT_NAME:
            return Field.create(((Faker)this.faker.get()).cat().name());
         case CAT_BREED:
            return Field.create(((Faker)this.faker.get()).cat().breed());
         case CAT_REGISTRY:
            return Field.create(((Faker)this.faker.get()).cat().registry());
         case CODE_ASIN:
            return Field.create(((Faker)this.faker.get()).code().asin());
         case CODE_IMEI:
            return Field.create(((Faker)this.faker.get()).code().imei());
         case CODE_ISBN10:
            return Field.create(((Faker)this.faker.get()).code().isbn10());
         case CODE_ISBN13:
            return Field.create(((Faker)this.faker.get()).code().isbn13());
         case COLOR:
            return Field.create(((Faker)this.faker.get()).color().name());
         case COMMERCE_DEPARTMENT:
            return Field.create(((Faker)this.faker.get()).commerce().department());
         case COMMERCE_COLOR:
            return Field.create(((Faker)this.faker.get()).commerce().color());
         case COMMERCE_MATERIAL:
            return Field.create(((Faker)this.faker.get()).commerce().material());
         case COMMERCE_PRICE:
            return Field.create(((Faker)this.faker.get()).commerce().price());
         case COMMERCE_PRODUCT_NAME:
            return Field.create(((Faker)this.faker.get()).commerce().productName());
         case COMMERCE_PROMOTION_CODE:
            return Field.create(((Faker)this.faker.get()).commerce().promotionCode());
         case COMPANY_NAME:
            return Field.create(((Faker)this.faker.get()).company().name());
         case COMPANY_INDUSTRY:
            return Field.create(((Faker)this.faker.get()).company().industry());
         case COMPANY_BUZZWORD:
            return Field.create(((Faker)this.faker.get()).company().buzzword());
         case COMPANY_URL:
            return Field.create(((Faker)this.faker.get()).company().url());
         case CRYPTO_MD5:
            return Field.create(((Faker)this.faker.get()).crypto().md5());
         case CRYPTO_SHA1:
            return Field.create(((Faker)this.faker.get()).crypto().sha1());
         case CRYPTO_SHA256:
            return Field.create(((Faker)this.faker.get()).crypto().sha256());
         case CRYPTO_SHA512:
            return Field.create(((Faker)this.faker.get()).crypto().sha512());
         case DEMOGRAPHIC:
            return Field.create(((Faker)this.faker.get()).demographic().race());
         case EDUCATOR:
            return Field.create(((Faker)this.faker.get()).educator().university());
         case EMAIL:
            return Field.create(((Faker)this.faker.get()).internet().emailAddress());
         case FILE:
            return Field.create(((Faker)this.faker.get()).file().fileName());
         case FINANCE:
            return Field.create(((Faker)this.faker.get()).finance().creditCard());
         case FOOD:
            return Field.create(((Faker)this.faker.get()).food().ingredient());
         case GAMEOFTHRONES:
            return Field.create(((Faker)this.faker.get()).gameOfThrones().character());
         case HACKER:
            return Field.create(((Faker)this.faker.get()).hacker().abbreviation());
         case IDNUMBER:
            return Field.create(((Faker)this.faker.get()).idNumber().valid());
         case INTERNET:
            return Field.create(((Faker)this.faker.get()).internet().domainName());
         case LOREM:
            return Field.create(((Faker)this.faker.get()).lorem().character());
         case MUSIC:
            return Field.create(((Faker)this.faker.get()).music().chord());
         case NAME:
            return Field.create(((Faker)this.faker.get()).name().fullName());
         case PHONENUMBER:
            return Field.create(((Faker)this.faker.get()).phoneNumber().cellPhone());
         case POKEMON:
            return Field.create(((Faker)this.faker.get()).pokemon().name());
         case RACE:
            return Field.create(((Faker)this.faker.get()).demographic().race());
         case SEX:
            return Field.create(((Faker)this.faker.get()).demographic().sex());
         case SHAKESPEARE:
            return Field.create(((Faker)this.faker.get()).shakespeare().romeoAndJulietQuote());
         case SLACKEMOJI:
            return Field.create(((Faker)this.faker.get()).slackEmoji().celebration());
         case SPACE:
            return Field.create(((Faker)this.faker.get()).space().company());
         case SSN:
            return Field.create(((Faker)this.faker.get()).idNumber().ssnValid());
         case STOCK:
            return Field.create(((Faker)this.faker.get()).stock().nsdqSymbol());
         case SUPERHERO:
            return Field.create(((Faker)this.faker.get()).superhero().name());
         case TEAM:
            return Field.create(((Faker)this.faker.get()).team().name());
         case UNIVERSITY:
            return Field.create(((Faker)this.faker.get()).university().name());
         default:
            return null;
      }
   }

   public Date getRandomDate() {
      GregorianCalendar gc = new GregorianCalendar();
      gc.set(randBetween(1990, 2020), randBetween(1, gc.getActualMaximum(2)), randBetween(1, gc.getActualMaximum(5)), 0, 0, 0);
      return gc.getTime();
   }

   public Date getRandomTime() {
      GregorianCalendar gc = new GregorianCalendar();
      gc.set(1970, 0, 1, randBetween(0, gc.getActualMaximum(11)), randBetween(0, gc.getActualMaximum(12)), randBetween(0, gc.getActualMaximum(13)));
      return gc.getTime();
   }

   public Date getRandomDateTime() {
      GregorianCalendar gc = new GregorianCalendar();
      gc.set(randBetween(1990, 2020), randBetween(1, gc.getActualMaximum(2)), randBetween(1, gc.getActualMaximum(5)), randBetween(0, gc.getActualMaximum(11)), randBetween(0, gc.getActualMaximum(12)), randBetween(0, gc.getActualMaximum(13)));
      return gc.getTime();
   }

   public ZonedDateTime getRandomZonedDateTime() {
      String zoneId = (String)this.tzValues.get(randBetween(0, this.tzValues.size() - 1));
      return ZonedDateTime.of(randBetween(1990, 2020), randBetween(1, 12), randBetween(1, 28), randBetween(0, 23), randBetween(0, 59), 0, 0, ZoneId.of(zoneId));
   }

   public static int randBetween(int start, int end) {
      return start + (int)Math.round(Math.random() * (double)(end - start));
   }

   public static class DataGeneratorConfig {
      @ConfigDef(
         required = true,
         type = com.streamsets.pipeline.api.ConfigDef.Type.STRING,
         label = "Field Name",
         displayMode = DisplayMode.BASIC
      )
      public String field;
      @ConfigDef(
         required = true,
         type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
         label = "Field Type",
         defaultValue = "STRING",
         displayMode = DisplayMode.BASIC
      )
      @ValueChooserModel(TypeChooserValueProvider.class)
      public Type type;
      @ConfigDef(
         required = true,
         type = com.streamsets.pipeline.api.ConfigDef.Type.NUMBER,
         defaultValue = "10",
         label = "Precision",
         description = "Precision of the generated decimal.",
         min = 0L,
         dependsOn = "type",
         displayMode = DisplayMode.BASIC,
         triggeredByValue = {"DECIMAL"}
      )
      public long precision;
      @ConfigDef(
         required = true,
         type = com.streamsets.pipeline.api.ConfigDef.Type.NUMBER,
         defaultValue = "2",
         label = "Scale",
         description = "Scale of the generated decimal.",
         min = 0L,
         dependsOn = "type",
         displayMode = DisplayMode.BASIC,
         triggeredByValue = {"DECIMAL"}
      )
      public int scale;
      @ConfigDef(
         required = false,
         type = com.streamsets.pipeline.api.ConfigDef.Type.MAP,
         label = "Field Attributes",
         description = "Attributes to add to the generated field",
         displayMode = DisplayMode.BASIC
      )
      public Map fieldAttributes = new HashMap();
   }

   static enum Type {
      STRING,
      INTEGER,
      LONG,
      FLOAT,
      DOUBLE,
      DATE,
      DATETIME,
      ZONED_DATETIME,
      TIME,
      BOOLEAN,
      DECIMAL,
      BYTE_ARRAY,
      LONG_SEQUENCE,
      ADDRESS_FULL_ADDRESS,
      ADDRESS_BUILDING_NUMBER,
      ADDRESS_STREET_ADDRESS,
      ADDRESS_CITY,
      ADDRESS_STATE,
      ADDRESS_COUNTRY,
      ADDRESS_LATITUDE,
      ADDRESS_LONGITUDE,
      APP_NAME,
      APP_AUTHOR,
      APP_VERSION,
      ARTIST_NAME,
      BOOK_TITLE,
      BOOK_AUTHOR,
      BOOK_GENRE,
      BOOK_PUBLISHER,
      BUSINESS_CREDIT_CARD_NUMBER,
      BUSINESS_CREDIT_CARD_EXPIRY,
      BUSINESS_CREDIT_CARD_TYPE,
      CAT_NAME,
      CAT_BREED,
      CAT_REGISTRY,
      CODE_ASIN,
      CODE_IMEI,
      CODE_ISBN10,
      CODE_ISBN13,
      COLOR,
      COMMERCE_DEPARTMENT,
      COMMERCE_COLOR,
      COMMERCE_MATERIAL,
      COMMERCE_PRICE,
      COMMERCE_PRODUCT_NAME,
      COMMERCE_PROMOTION_CODE,
      COMPANY_NAME,
      COMPANY_INDUSTRY,
      COMPANY_BUZZWORD,
      COMPANY_URL,
      CRYPTO_MD5,
      CRYPTO_SHA1,
      CRYPTO_SHA256,
      CRYPTO_SHA512,
      DEMOGRAPHIC,
      EDUCATOR,
      EMAIL,
      FILE,
      FINANCE,
      FOOD,
      GAMEOFTHRONES,
      HACKER,
      IDNUMBER,
      INTERNET,
      LOREM,
      MUSIC,
      NAME,
      PHONENUMBER,
      POKEMON,
      RACE,
      SEX,
      SHAKESPEARE,
      SLACKEMOJI,
      SPACE,
      SSN,
      STOCK,
      SUPERHERO,
      TEAM,
      UNIVERSITY;

      // $FF: synthetic method
      private static Type[] $values() {
         return new Type[]{STRING, INTEGER, LONG, FLOAT, DOUBLE, DATE, DATETIME, ZONED_DATETIME, TIME, BOOLEAN, DECIMAL, BYTE_ARRAY, LONG_SEQUENCE, ADDRESS_FULL_ADDRESS, ADDRESS_BUILDING_NUMBER, ADDRESS_STREET_ADDRESS, ADDRESS_CITY, ADDRESS_STATE, ADDRESS_COUNTRY, ADDRESS_LATITUDE, ADDRESS_LONGITUDE, APP_NAME, APP_AUTHOR, APP_VERSION, ARTIST_NAME, BOOK_TITLE, BOOK_AUTHOR, BOOK_GENRE, BOOK_PUBLISHER, BUSINESS_CREDIT_CARD_NUMBER, BUSINESS_CREDIT_CARD_EXPIRY, BUSINESS_CREDIT_CARD_TYPE, CAT_NAME, CAT_BREED, CAT_REGISTRY, CODE_ASIN, CODE_IMEI, CODE_ISBN10, CODE_ISBN13, COLOR, COMMERCE_DEPARTMENT, COMMERCE_COLOR, COMMERCE_MATERIAL, COMMERCE_PRICE, COMMERCE_PRODUCT_NAME, COMMERCE_PROMOTION_CODE, COMPANY_NAME, COMPANY_INDUSTRY, COMPANY_BUZZWORD, COMPANY_URL, CRYPTO_MD5, CRYPTO_SHA1, CRYPTO_SHA256, CRYPTO_SHA512, DEMOGRAPHIC, EDUCATOR, EMAIL, FILE, FINANCE, FOOD, GAMEOFTHRONES, HACKER, IDNUMBER, INTERNET, LOREM, MUSIC, NAME, PHONENUMBER, POKEMON, RACE, SEX, SHAKESPEARE, SLACKEMOJI, SPACE, SSN, STOCK, SUPERHERO, TEAM, UNIVERSITY};
      }
   }

   public class GeneratorRunnable implements Runnable {
      int threadId;
      int remainingRecords;
      boolean infiniteRecords;
      boolean firstBatch;

      GeneratorRunnable(int threadId, int threadNumberOfRecords) {
         this.threadId = threadId;
         this.remainingRecords = threadNumberOfRecords;
         this.infiniteRecords = threadNumberOfRecords == 0;
         this.firstBatch = true;
      }

      public void run() {
         Thread.currentThread().setName("RandomDataGenerator-" + this.threadId + "::" + ((PushSource.Context)RandomDataGeneratorSource.this.getContext()).getPipelineId());

         while(!((PushSource.Context)RandomDataGeneratorSource.this.getContext()).isStopped() && (this.infiniteRecords || this.remainingRecords > 0)) {
            RandomDataGeneratorSource.LOG.trace("Starting new batch in thread {}", this.threadId);
            BatchContext batchContext = ((PushSource.Context)RandomDataGeneratorSource.this.getContext()).startBatch();
            Timer.Context tc = RandomDataGeneratorSource.this.dataGeneratorTimer.time();
            int recordsInBatch = this.infiniteRecords ? RandomDataGeneratorSource.this.maxBatchSize : Math.min(RandomDataGeneratorSource.this.maxBatchSize, this.remainingRecords);

            for(int i = 0; i < recordsInBatch; ++i) {
               RandomDataGeneratorSource.this.createRecord(this.threadId, i, batchContext);
            }

            tc.stop();
            if (!this.firstBatch && RandomDataGeneratorSource.this.delay > 0 && !((PushSource.Context)RandomDataGeneratorSource.this.getContext()).isPreview()) {
               ((PushSource.Context)RandomDataGeneratorSource.this.getContext()).localIdleCall(() -> {
                  ThreadUtil.sleep((long)RandomDataGeneratorSource.this.delay);
                  return null;
               }, (ix) -> {
                  return true;
               }, "thread.sleep({})", new Object[]{RandomDataGeneratorSource.this.delay});
            }

            ((PushSource.Context)RandomDataGeneratorSource.this.getContext()).processBatch(batchContext);
            this.remainingRecords -= recordsInBatch;
            this.firstBatch = false;
         }

      }
   }

   static enum RootType {
      MAP,
      LIST_MAP;

      // $FF: synthetic method
      private static RootType[] $values() {
         return new RootType[]{MAP, LIST_MAP};
      }
   }
}
