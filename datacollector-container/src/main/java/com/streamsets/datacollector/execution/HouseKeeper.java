package com.streamsets.datacollector.execution;

public interface HouseKeeper extends Runnable {
   long getDelayToFirstRunMs();

   long getFrequencyMs();
}
