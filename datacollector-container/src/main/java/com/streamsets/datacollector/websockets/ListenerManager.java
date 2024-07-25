package com.streamsets.datacollector.websockets;

public interface ListenerManager<T> {
   void register(T var1);

   void unregister(T var1);
}
