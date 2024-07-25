package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.RedoLogBound;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class LogListManager {
   private final List<RedoLog> currentLogList = new ArrayList();
   private LocalDateTime currentLogListLastUpdate = LocalDateTime.now();

   public LocalDateTime getCurrentLogListLastUpdate() {
      return this.currentLogListLastUpdate;
   }

   public Set toSetOfPaths() {
      return (Set)this.currentLogList.stream().map(RedoLog::getPath).collect(Collectors.toSet());
   }

   public List toListOfPaths() {
      return (List)this.currentLogList.stream().map(RedoLog::getPath).collect(Collectors.toList());
   }

   public RedoLogBound findClosestLowerBound(LocalDateTime start) {
      RedoLogBound redoLogBound = new RedoLogBound();
      Iterator var3 = this.currentLogList.iterator();

      while(true) {
         RedoLog redoLog;
         do {
            do {
               if (!var3.hasNext()) {
                  if (redoLogBound.isNull()) {
                     var3 = this.currentLogList.iterator();

                     label58:
                     while(true) {
                        do {
                           do {
                              if (!var3.hasNext()) {
                                 break label58;
                              }

                              redoLog = (RedoLog)var3.next();
                           } while(!redoLog.timeAfter(start));
                        } while(!redoLogBound.isNull() && !redoLogBound.redologEndsAfter(redoLog));

                        redoLogBound.setRedolog(redoLog).setTime(redoLog.getNextTime()).setScn(redoLog.getNextChange());
                     }
                  }

                  if (redoLogBound.isNull()) {
                     var3 = this.currentLogList.iterator();

                     while(true) {
                        do {
                           do {
                              if (!var3.hasNext()) {
                                 return redoLogBound;
                              }

                              redoLog = (RedoLog)var3.next();
                           } while(!redoLog.timeBefore(start));
                        } while(!redoLogBound.isNull() && !redoLogBound.redologStartsBefore(redoLog));

                        redoLogBound.setRedolog(redoLog).setTime(redoLog.getFirstTime()).setScn(redoLog.getFirstChange());
                     }
                  }

                  return redoLogBound;
               }

               redoLog = (RedoLog)var3.next();
            } while(!redoLog.timeWithin(start));
         } while(!redoLogBound.isNull() && !redoLogBound.redologStartsAfter(redoLog));

         redoLogBound.setRedolog(redoLog).setTime(redoLog.getFirstTime()).setScn(redoLog.getFirstChange());
      }
   }

   public RedoLogBound findClosestUpperBound(LocalDateTime end) {
      RedoLogBound redoLogBound = new RedoLogBound();
      Iterator var3 = this.currentLogList.iterator();

      while(true) {
         RedoLog redoLog;
         do {
            do {
               if (!var3.hasNext()) {
                  if (redoLogBound.isNull()) {
                     var3 = this.currentLogList.iterator();

                     label58:
                     while(true) {
                        do {
                           do {
                              if (!var3.hasNext()) {
                                 break label58;
                              }

                              redoLog = (RedoLog)var3.next();
                           } while(!redoLog.timeBefore(end));
                        } while(!redoLogBound.isNull() && !redoLogBound.redologStartsBefore(redoLog));

                        redoLogBound.setRedolog(redoLog).setTime(redoLog.getFirstTime()).setScn(redoLog.getFirstChange());
                     }
                  }

                  if (redoLogBound.isNull()) {
                     var3 = this.currentLogList.iterator();

                     while(true) {
                        do {
                           do {
                              if (!var3.hasNext()) {
                                 return redoLogBound;
                              }

                              redoLog = (RedoLog)var3.next();
                           } while(!redoLog.timeAfter(end));
                        } while(!redoLogBound.isNull() && !redoLogBound.redologEndsAfter(redoLog));

                        redoLogBound.setRedolog(redoLog).setTime(redoLog.getNextTime()).setScn(redoLog.getNextChange());
                     }
                  }

                  return redoLogBound;
               }

               redoLog = (RedoLog)var3.next();
            } while(!redoLog.timeWithin(end));
         } while(!redoLogBound.isNull() && !redoLogBound.redologEndsBefore(redoLog));

         redoLogBound.setRedolog(redoLog).setTime(redoLog.getNextTime()).setScn(redoLog.getNextChange());
      }
   }

   public List getThreadsFromRedoLogs() {
      return (List)this.currentLogList.stream().map(RedoLog::getThread).distinct().collect(Collectors.toList());
   }

   public boolean contains(RedoLog key) {
      return this.currentLogList.contains(key);
   }

   public boolean isEmpty() {
      return this.currentLogList.isEmpty();
   }

   public void add(RedoLog log) {
      this.currentLogList.add(log);
      this.currentLogListLastUpdate = LocalDateTime.now();
   }

   public void removePath(RedoLog redoLog) {
      this.currentLogList.removeIf((log) -> {
         return log.getPath().equals(redoLog.getPath());
      });
   }

   public void clear() {
      this.currentLogList.clear();
      this.currentLogListLastUpdate = LocalDateTime.now();
   }

   public List findByThreadAndSequence(BigDecimal thread, BigDecimal sequence) {
      return (List)this.currentLogList.stream().filter((redoLog) -> {
         return redoLog.getThread().equals(thread) && redoLog.getSequence().equals(sequence);
      }).collect(Collectors.toList());
   }

   public Iterator iterator() {
      return new ObservedIterator();
   }

   private class ObservedIterator implements Iterator {
      private final Iterator underlyingIterator;
      private RedoLog current;

      private ObservedIterator() {
         this.underlyingIterator = LogListManager.this.currentLogList.iterator();
         this.current = null;
      }

      public boolean hasNext() {
         return this.underlyingIterator.hasNext();
      }

      public RedoLog next() {
         this.current = (RedoLog)this.underlyingIterator.next();
         return this.current;
      }

      public void remove() {
         this.underlyingIterator.remove();
         if (this.current != null) {
            LogListManager.this.currentLogListLastUpdate = LocalDateTime.now();
            this.current = null;
         }

      }

      // $FF: synthetic method
      ObservedIterator(Object x1) {
         this();
      }
   }
}
