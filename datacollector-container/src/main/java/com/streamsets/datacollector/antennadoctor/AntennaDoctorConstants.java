package com.streamsets.datacollector.antennadoctor;

public final class AntennaDoctorConstants {
   public static final String CONF_ENABLE = "antennadoctor.enable";
   public static final boolean DEFAULT_ENABLE = false;
   public static final String CONF_OVERRIDE_ENABLE = "antennadoctor.override.enable";
   public static final boolean DEFAULT_OVERRIDE_ENABLE = false;
   public static final String CONF_UPDATE_ENABLE = "antennadoctor.update.enable";
   public static final boolean DEFAULT_UPDATE_ENABLE = true;
   public static final String CONF_UPDATE_DELAY = "antennadoctor.update.delay";
   public static final int DEFAULT_UPDATE_DELAY = 5;
   public static final String CONF_UPDATE_PERIOD = "antennadoctor.update.period";
   public static final int DEFAULT_UPDATE_PERIOD = 720;
   public static final String CONF_UPDATE_URL = "antennadoctor.update.url";
   public static final String DEFAULT_UPDATE_URL = "https://antenna.streamsets.com";
   public static final String FILE_DATABASE = "antenna-doctor-rules.json";
   public static final String DIR_REPOSITORY = "antennadoctor";
   public static final String FILE_OVERRIDE = "antenna-doctor-override.json";
   public static final String URL_MANIFEST = "manifest.json";
   public static final String URL_VERSION_END = ".json.gz";
}
