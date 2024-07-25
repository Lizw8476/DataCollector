package com.streamsets.datacollector.event.json;

public class HistogramJson {
   private long count;
   private long max;
   private double mean;
   private long min;
   private double p50;
   private double p75;
   private double p95;
   private double p98;
   private double p99;
   private double p999;
   private double stddev;

   public long getCount() {
      return this.count;
   }

   public long getMax() {
      return this.max;
   }

   public double getMean() {
      return this.mean;
   }

   public long getMin() {
      return this.min;
   }

   public double getP50() {
      return this.p50;
   }

   public double getP75() {
      return this.p75;
   }

   public double getP95() {
      return this.p95;
   }

   public double getP98() {
      return this.p98;
   }

   public double getP99() {
      return this.p99;
   }

   public double getP999() {
      return this.p999;
   }

   public double getStddev() {
      return this.stddev;
   }

   public void setCount(long count) {
      this.count = count;
   }

   public void setMax(long max) {
      this.max = max;
   }

   public void setMean(double mean) {
      this.mean = mean;
   }

   public void setMin(long min) {
      this.min = min;
   }

   public void setP50(double p50) {
      this.p50 = p50;
   }

   public void setP75(double p75) {
      this.p75 = p75;
   }

   public void setP95(double p95) {
      this.p95 = p95;
   }

   public void setP98(double p98) {
      this.p98 = p98;
   }

   public void setP99(double p99) {
      this.p99 = p99;
   }

   public void setP999(double p999) {
      this.p999 = p999;
   }

   public void setStddev(double stddev) {
      this.stddev = stddev;
   }
}
