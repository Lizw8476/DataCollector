package com.streamsets.pipeline.stage.processor.geolocation;

import com.google.api.client.util.Sets;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Throwables;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.Maps;
import com.google.common.net.InetAddresses;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.exception.AddressNotFoundException;
import com.maxmind.geoip2.exception.GeoIp2Exception;
import com.maxmind.geoip2.model.AnonymousIpResponse;
import com.maxmind.geoip2.model.CityResponse;
import com.maxmind.geoip2.model.ConnectionTypeResponse;
import com.maxmind.geoip2.model.CountryResponse;
import com.maxmind.geoip2.model.DomainResponse;
import com.maxmind.geoip2.model.IspResponse;
import com.maxmind.geoip2.record.Location;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GeolocationProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(GeolocationProcessor.class);
   private static final InetAddress KNOWN_GOOD_ADDRESS;
   private final List dbConfigs;
   private final List configs;
   private final GeolocationMissingAddressAction missingAddressAction;
   private Map readers = Maps.newHashMap();
   private LoadingCache responseCache;
   private DefaultErrorRecordHandler errorRecordHandler;

   public GeolocationProcessor(List dbConfigs, GeolocationMissingAddressAction missingAddressAction, List configs) {
      this.dbConfigs = dbConfigs;
      this.missingAddressAction = missingAddressAction;
      this.configs = configs;
   }

   protected List init() {
      List result = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      Set supportedFields = Sets.newHashSet();
      Iterator var3 = this.dbConfigs.iterator();

      while(true) {
         while(var3.hasNext()) {
            GeolocationDatabaseConfig dbConfig = (GeolocationDatabaseConfig)var3.next();
            File database = new File(dbConfig.geoIP2DBFile);
            if ((((Processor.Context)this.getContext()).getExecutionMode() == ExecutionMode.CLUSTER_BATCH || ((Processor.Context)this.getContext()).getExecutionMode() == ExecutionMode.CLUSTER_YARN_STREAMING) && database.isAbsolute()) {
               result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "dbConfigs", Errors.GEOIP_10, new Object[]{dbConfig.geoIP2DBFile}));
            } else {
               if (!database.isAbsolute()) {
                  database = (new File(((Processor.Context)this.getContext()).getResourcesDirectory(), dbConfig.geoIP2DBFile)).getAbsoluteFile();
               }

               if (database.isFile()) {
                  try {
                     DatabaseReader reader = (new DatabaseReader.Builder(database)).build();
                     supportedFields.addAll(dbConfig.geoIP2DBType.supportedFields);
                     switch (dbConfig.geoIP2DBType) {
                        case COUNTRY:
                           reader.country(KNOWN_GOOD_ADDRESS);
                           break;
                        case CITY:
                           reader.city(KNOWN_GOOD_ADDRESS);
                           break;
                        case DOMAIN:
                           reader.domain(KNOWN_GOOD_ADDRESS);
                           break;
                        case ANONYMOUS_IP:
                           reader.anonymousIp(KNOWN_GOOD_ADDRESS);
                           break;
                        case ISP:
                           reader.isp(KNOWN_GOOD_ADDRESS);
                           break;
                        case CONNECTION_TYPE:
                           reader.connectionType(KNOWN_GOOD_ADDRESS);
                           break;
                        default:
                           throw new IllegalStateException(Utils.format("Unknown configuration value: ", new Object[]{dbConfig.geoIP2DBType}));
                     }

                     this.readers.put(dbConfig.geoIP2DBType, reader);
                  } catch (IOException var7) {
                     result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "dbConfigs", Errors.GEOIP_01, new Object[]{database.getPath(), var7}));
                     LOG.info(Utils.format(Errors.GEOIP_01.getMessage(), new Object[]{var7}), var7);
                  } catch (UnsupportedOperationException var8) {
                     result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "dbConfigs", Errors.GEOIP_05, new Object[]{dbConfig.geoIP2DBFile, dbConfig.geoIP2DBType}));
                     LOG.info(Utils.format(Errors.GEOIP_05.getMessage(), new Object[]{dbConfig.geoIP2DBFile, dbConfig.geoIP2DBType}), var8);
                  } catch (GeoIp2Exception var9) {
                     result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "dbConfigs", Errors.GEOIP_07, new Object[]{var9}));
                     LOG.error(Utils.format(Errors.GEOIP_07.getMessage(), new Object[]{var9}), var9);
                  }
               } else {
                  result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "dbConfigs", Errors.GEOIP_00, new Object[]{dbConfig.geoIP2DBFile}));
               }
            }
         }

         var3 = this.configs.iterator();

         GeolocationFieldConfig config;
         while(var3.hasNext()) {
            config = (GeolocationFieldConfig)var3.next();
            if (!supportedFields.contains(config.targetType)) {
               result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "fieldTypeConverterConfigs", Errors.GEOIP_12, new Object[]{config.targetType, config.targetType.supportedDbTypes}));
            }
         }

         if (this.configs.isEmpty()) {
            result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "fieldTypeConverterConfigs", Errors.GEOIP_04, new Object[0]));
         }

         var3 = this.configs.iterator();

         while(true) {
            label70:
            do {
               while(var3.hasNext()) {
                  config = (GeolocationFieldConfig)var3.next();
                  if (config.inputFieldName != null && !config.inputFieldName.isEmpty()) {
                     continue label70;
                  }

                  result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "fieldTypeConverterConfigs", Errors.GEOIP_08, new Object[0]));
               }

               this.createResponseCache();
               return result;
            } while(config.outputFieldName != null && !config.outputFieldName.isEmpty());

            result.add(((Processor.Context)this.getContext()).createConfigIssue("GEOLOCATION", "fieldTypeConverterConfigs", Errors.GEOIP_09, new Object[0]));
         }
      }
   }

   private void createResponseCache() {
      this.responseCache = CacheBuilder.newBuilder().maximumSize(1000L).build(new CacheLoader<Field, Map>() {
         public Map load(Field field) throws Exception {
            Map responses = Maps.newHashMap();

            Map.Entry entry;
            Object resp;
            for(Iterator var3 = GeolocationProcessor.this.readers.entrySet().iterator(); var3.hasNext(); responses.put((GeolocationDBType)entry.getKey(), resp)) {
               entry = (Map.Entry)var3.next();
               DatabaseReader reader = (DatabaseReader)Utils.checkNotNull((DatabaseReader)entry.getValue(), "DatabaseReader");
               resp = null;
               switch ((GeolocationDBType)entry.getKey()) {
                  case COUNTRY:
                     resp = reader.country(GeolocationProcessor.this.toAddress(field));
                     break;
                  case CITY:
                     resp = reader.city(GeolocationProcessor.this.toAddress(field));
                     break;
                  case DOMAIN:
                     resp = reader.domain(GeolocationProcessor.this.toAddress(field));
                     break;
                  case ANONYMOUS_IP:
                     resp = reader.anonymousIp(GeolocationProcessor.this.toAddress(field));
                     break;
                  case ISP:
                     resp = reader.isp(GeolocationProcessor.this.toAddress(field));
                     break;
                  case CONNECTION_TYPE:
                     resp = reader.connectionType(GeolocationProcessor.this.toAddress(field));
               }
            }

            return responses;
         }
      });
   }

   public void destroy() {
      Iterator var1 = this.readers.values().iterator();

      while(var1.hasNext()) {
         DatabaseReader reader = (DatabaseReader)var1.next();
         IOUtils.closeQuietly(reader);
      }

      super.destroy();
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      try {
         Iterator var3 = this.configs.iterator();

         while(var3.hasNext()) {
            GeolocationFieldConfig config = (GeolocationFieldConfig)var3.next();
            Field field = record.get(config.inputFieldName);
            if (field == null) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GEOIP_11, new Object[]{record.getHeader().getSourceId(), config.inputFieldName}));
               return;
            }

            Object cause;
            try {
               Map responses = (Map)this.responseCache.get(field);
               cause = null;
               CityResponse cityResp;
               AnonymousIpResponse anonResp;
               DomainResponse domainResp;
               ConnectionTypeResponse connResp;
               IspResponse ispResp;
               Location location;
               switch (config.targetType) {
                  case COUNTRY_NAME:
                     String name;
                     if (responses.containsKey(GeolocationDBType.COUNTRY)) {
                        CountryResponse countryResp = (CountryResponse)responses.get(GeolocationDBType.COUNTRY);
                        name = countryResp.getCountry().getName();
                     } else {
                        cityResp = (CityResponse)responses.get(GeolocationDBType.CITY);
                        name = cityResp.getCountry().getName();
                     }

                     record.set(config.outputFieldName, Field.create(name));
                     break;
                  case COUNTRY_ISO_CODE:
                     String isoCode;
                     if (responses.containsKey(GeolocationDBType.COUNTRY)) {
                        CountryResponse countryResp = (CountryResponse)responses.get(GeolocationDBType.COUNTRY);
                        isoCode = countryResp.getCountry().getIsoCode();
                     } else {
                        cityResp = (CityResponse)responses.get(GeolocationDBType.CITY);
                        isoCode = cityResp.getCountry().getIsoCode();
                     }

                     record.set(config.outputFieldName, Field.create(isoCode));
                     break;
                  case CITY_NAME:
                     cityResp = (CityResponse)responses.get(GeolocationDBType.CITY);
                     record.set(config.outputFieldName, Field.create(cityResp.getCity().getName()));
                     break;
                  case LATITUDE:
                     cityResp = (CityResponse)responses.get(GeolocationDBType.CITY);
                     location = cityResp.getLocation();
                     record.set(config.outputFieldName, Field.create(Type.DOUBLE, location == null ? null : location.getLatitude()));
                     break;
                  case LONGITUDE:
                     cityResp = (CityResponse)responses.get(GeolocationDBType.CITY);
                     location = cityResp.getLocation();
                     record.set(config.outputFieldName, Field.create(Type.DOUBLE, location == null ? null : location.getLongitude()));
                     break;
                  case IS_ANONYMOUS:
                     anonResp = (AnonymousIpResponse)responses.get(GeolocationDBType.ANONYMOUS_IP);
                     record.set(config.outputFieldName, Field.create(anonResp.isAnonymous()));
                     break;
                  case IS_ANONYMOUS_VPN:
                     anonResp = (AnonymousIpResponse)responses.get(GeolocationDBType.ANONYMOUS_IP);
                     record.set(config.outputFieldName, Field.create(anonResp.isAnonymousVpn()));
                     break;
                  case IS_HOSTING_PROVIDER:
                     anonResp = (AnonymousIpResponse)responses.get(GeolocationDBType.ANONYMOUS_IP);
                     record.set(config.outputFieldName, Field.create(anonResp.isHostingProvider()));
                     break;
                  case IS_PUBLIC_PROXY:
                     anonResp = (AnonymousIpResponse)responses.get(GeolocationDBType.ANONYMOUS_IP);
                     record.set(config.outputFieldName, Field.create(anonResp.isPublicProxy()));
                     break;
                  case IS_TOR_EXIT_NODE:
                     anonResp = (AnonymousIpResponse)responses.get(GeolocationDBType.ANONYMOUS_IP);
                     record.set(config.outputFieldName, Field.create(anonResp.isTorExitNode()));
                     break;
                  case DOMAIN:
                     domainResp = (DomainResponse)responses.get(GeolocationDBType.DOMAIN);
                     record.set(config.outputFieldName, Field.create(domainResp.getDomain()));
                     break;
                  case CONNECTION_TYPE:
                     connResp = (ConnectionTypeResponse)responses.get(GeolocationDBType.CONNECTION_TYPE);
                     record.set(config.outputFieldName, Field.create(connResp.getConnectionType().toString()));
                     break;
                  case AUTONOMOUS_SYSTEM_NUMBER:
                     ispResp = (IspResponse)responses.get(GeolocationDBType.ISP);
                     record.set(config.outputFieldName, Field.create(ispResp.getAutonomousSystemNumber()));
                     break;
                  case AUTONOMOUS_SYSTEM_ORG:
                     ispResp = (IspResponse)responses.get(GeolocationDBType.ISP);
                     record.set(config.outputFieldName, Field.create(ispResp.getAutonomousSystemOrganization()));
                     break;
                  case ISP:
                     ispResp = (IspResponse)responses.get(GeolocationDBType.ISP);
                     record.set(config.outputFieldName, Field.create(ispResp.getIsp()));
                     break;
                  case ORGANIZATION:
                     ispResp = (IspResponse)responses.get(GeolocationDBType.ISP);
                     record.set(config.outputFieldName, Field.create(ispResp.getOrganization()));
                     break;
                  case CITY_FULL_JSON:
                     cityResp = (CityResponse)responses.get(GeolocationDBType.CITY);
                     record.set(config.outputFieldName, Field.create(cityResp.toJson()));
                     break;
                  case COUNTRY_FULL_JSON:
                     CountryResponse countryResp = (CountryResponse)responses.get(GeolocationDBType.COUNTRY);
                     record.set(config.outputFieldName, Field.create(countryResp.toJson()));
                     break;
                  case ANONYMOUS_IP_FULL_JSON:
                     anonResp = (AnonymousIpResponse)responses.get(GeolocationDBType.ANONYMOUS_IP);
                     record.set(config.outputFieldName, Field.create(anonResp.toJson()));
                     break;
                  case DOMAIN_FULL_JSON:
                     domainResp = (DomainResponse)responses.get(GeolocationDBType.DOMAIN);
                     record.set(config.outputFieldName, Field.create(domainResp.toJson()));
                     break;
                  case CONNECTION_TYPE_FULL_JSON:
                     connResp = (ConnectionTypeResponse)responses.get(GeolocationDBType.CONNECTION_TYPE);
                     record.set(config.outputFieldName, Field.create(connResp.toJson()));
                     break;
                  case ISP_FULL_JSON:
                     ispResp = (IspResponse)responses.get(GeolocationDBType.ISP);
                     record.set(config.outputFieldName, Field.create(ispResp.toJson()));
                     break;
                  default:
                     throw new IllegalStateException(Utils.format("Unknown configuration value: ", new Object[]{config.targetType}));
               }
            } catch (UncheckedExecutionException | ExecutionException var16) {
               cause = var16.getCause();
               if (cause == null) {
                  cause = var16;
               }

               if (!(cause instanceof UnknownHostException) && !(cause instanceof AddressNotFoundException)) {
                  Throwables.propagateIfPossible((Throwable)cause, OnRecordErrorException.class);
                  Throwables.propagateIfInstanceOf((Throwable)cause, GeoIp2Exception.class);
                  Throwables.propagateIfInstanceOf((Throwable)cause, IOException.class);
                  Throwables.propagate((Throwable)cause);
               } else {
                  switch (this.missingAddressAction) {
                     case TO_ERROR:
                        LOG.debug(Utils.format(Errors.GEOIP_02.getMessage(), new Object[]{field.getValue(), config.inputFieldName, ((Throwable)cause).getMessage()}), (Throwable)cause);
                        this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GEOIP_02, new Object[]{field.getValue(), config.inputFieldName, ((Throwable)cause).getMessage()}));
                        return;
                     case REPLACE_WITH_NULLS:
                        record.set(config.outputFieldName, Field.create(config.targetType.fieldType, null));
                     case IGNORE:
                        break;
                     default:
                        throw new IllegalStateException(Utils.format("Unknown configuration value: ", new Object[]{this.missingAddressAction}));
                  }
               }
            }
         }
      } catch (GeoIp2Exception var17) {
         throw new StageException(Errors.GEOIP_03, new Object[]{var17});
      } catch (IOException var18) {
         throw new StageException(Errors.GEOIP_01, new Object[]{var18});
      }

      batchMaker.addRecord(record);
   }

   @VisibleForTesting
   InetAddress toAddress(Field field) throws UnknownHostException, OnRecordErrorException {
      switch (field.getType()) {
         case LONG:
         case INTEGER:
            return InetAddresses.fromInteger(field.getValueAsInteger());
         case STRING:
            String ip = field.getValueAsString();
            if (ip == null) {
               throw new OnRecordErrorException(Errors.GEOIP_13, new Object[0]);
            } else {
               ip = ip.trim();
               if (!ip.contains(".") && !ip.contains(":")) {
                  return InetAddresses.fromInteger(Integer.parseInt(ip));
               } else {
                  if (!InetAddresses.isInetAddress(ip)) {
                     throw new OnRecordErrorException(Errors.GEOIP_06, new Object[]{ip});
                  }

                  return InetAddresses.forString(ip);
               }
            }
         default:
            throw new IllegalStateException(Utils.format("Unknown field type: ", new Object[]{field.getType()}));
      }
   }

   static {
      try {
         KNOWN_GOOD_ADDRESS = InetAddress.getByAddress(new byte[]{8, 8, 8, 8});
      } catch (UnknownHostException var1) {
         throw new IllegalStateException("Unexpected exception: " + var1, var1);
      }
   }
}
