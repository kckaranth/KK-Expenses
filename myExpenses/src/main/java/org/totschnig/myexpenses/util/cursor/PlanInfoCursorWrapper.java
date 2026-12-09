package org.totschnig.myexpenses.util.cursor;

import static org.totschnig.myexpenses.db2.entities.PlanKt.prettyTimeInfo;
import static org.totschnig.myexpenses.provider.ConstantsKt.KEY_PLANID;
import static org.totschnig.myexpenses.provider.ConstantsKt.KEY_PLAN_INFO;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Events;
import android.text.TextUtils;

import androidx.collection.LongSparseArray;
import androidx.collection.SparseArrayCompat;

import org.totschnig.myexpenses.MyApplication;
import org.totschnig.myexpenses.provider.CalendarProviderProxy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import org.totschnig.myexpenses.provider.TransactionProvider;
import static org.totschnig.myexpenses.provider.ConstantsKt.KEY_ROWID;
import static org.totschnig.myexpenses.provider.ConstantsKt.KEY_TEMPLATEID;
import static org.totschnig.myexpenses.provider.ConstantsKt.KEY_INSTANCEID;

public class PlanInfoCursorWrapper extends CursorWrapperHelper {
  private final Context context;
  private final LongSparseArray<Integer> overdueCounts = new LongSparseArray<>();
  private final LongSparseArray<Long> overdue = new LongSparseArray<>();
  private final LongSparseArray<Long> upcoming = new LongSparseArray<>();
  private final LongSparseArray<String> planInfo = new LongSparseArray<>();
  private final SparseArrayCompat<Long> nextInstance = new SparseArrayCompat<>();
  private final ArrayList<Integer> sortedPositions = new ArrayList<>();
  private final boolean shouldSortByNextInstance;

  public PlanInfoCursorWrapper(Context context, Cursor cursor, boolean shouldSortByNextInstance, boolean initializePlanInfo) {
    super(cursor);
    this.context = context;
    if (initializePlanInfo) {
      this.shouldSortByNextInstance = shouldSortByNextInstance;
      initializePlanInfo();
    } else {
      this.shouldSortByNextInstance = false;
    }
  }

  private void initializePlanInfo() {
    String calendarId = ((MyApplication) context.getApplicationContext()).appComponent.plannerUtils().checkPlanner();
    Cursor wrapped = getWrappedCursor();
    if (wrapped.moveToFirst()) {
      ArrayList<Long> plans = new ArrayList<>();
      long planId;
      int columnIndexPlanId = getColumnIndexOrThrow(KEY_PLANID);
      while (!wrapped.isAfterLast()) {
        int wrappedPos = wrapped.getPosition();
        if ((planId = getLong(columnIndexPlanId)) != 0L) {
          plans.add(planId);
          long next = Long.MAX_VALUE;
          try {
            int executionColumn = wrapped.getColumnIndex("plan_execution");
            boolean manual = executionColumn >= 0 && !wrapped.isNull(executionColumn) && wrapped.getInt(executionColumn) == 0;
            next = getNextInstance(planId, wrapped.getLong(wrapped.getColumnIndexOrThrow(KEY_ROWID)), manual);
          } catch (SecurityException ignored) {
            // Calendar permission may have been revoked during loading.
          }
          upcoming.put(planId, next);
          if (shouldSortByNextInstance) {
            nextInstance.put(wrappedPos, next);
          }
        }
        sortedPositions.add(wrappedPos);
        wrapped.moveToNext();
      }
      if (shouldSortByNextInstance) {
        Collections.sort(sortedPositions, (lhs, rhs) -> {
          Long lhNextInstance = nextInstance.get(lhs);
          Long rhNextInstance = nextInstance.get(rhs);
          if (lhNextInstance == null) {
            if (rhNextInstance == null) {
              return 0;
            } else {
              return 1;
            }
          }
          if (rhNextInstance == null) {
            return -1;
          }
          return lhNextInstance.compareTo(rhNextInstance);
        });
      }
      if (!plans.isEmpty()) {
        Cursor c = context.getContentResolver().query(Events.CONTENT_URI,
            new String[]{
                Events._ID,
                Events.DTSTART,
                Events.RRULE,
            },
            Events._ID + " IN (" +
                TextUtils.join(",", plans) + ") AND " + Events.CALENDAR_ID + " = ?",
            new String[] { calendarId },
            null);
        if (c != null) {
          if (c.moveToFirst()) {
            while (!c.isAfterLast()) {
              planInfo.put(
                  c.getLong(c.getColumnIndexOrThrow(Events._ID)),
                  prettyTimeInfo(
                      context,
                      c.getString(c.getColumnIndexOrThrow(Events.RRULE)),
                      c.getLong(c.getColumnIndexOrThrow(Events.DTSTART))));
              c.moveToNext();
            }
          }
          c.close();
        }
      }
    }
  }

  private long getNextInstance(long planId, long templateId, boolean manual) {
    HashSet<Long> closed = new HashSet<>();
    try (Cursor status = context.getContentResolver().query(
        TransactionProvider.PLAN_INSTANCE_STATUS_URI, new String[]{KEY_INSTANCEID},
        KEY_TEMPLATEID + " = ?", new String[]{String.valueOf(templateId)}, null)) {
      if (status == null) return Long.MAX_VALUE;
      while (status.moveToNext()) closed.add(status.getLong(0));
    }
    //we go in three passes in order to prevent calendar provider from having to expand too much instances
    //1) one week 2) one month 3) one year
    java.util.Calendar today = java.util.Calendar.getInstance();
    today.set(java.util.Calendar.HOUR_OF_DAY, 0);
    today.set(java.util.Calendar.MINUTE, 0);
    today.set(java.util.Calendar.SECOND, 0);
    today.set(java.util.Calendar.MILLISECOND, 0);
    long now = today.getTimeInMillis();
    if (manual) {
      java.util.Calendar start = (java.util.Calendar) today.clone();
      start.add(java.util.Calendar.DAY_OF_YEAR, -31);
      long past = findOpen(planId, closed, start.getTimeInMillis(), now, true);
      if (past != Long.MAX_VALUE) overdue.put(planId, past);
    }
    long inOneWeek = now + (7 * 24 * 60 * 60 * 1000);
    long inOneMonth = now + (31 * 24 * 60 * 60 * 1000L);
    long inOneYear = now + (366 * 24 * 60 * 60 * 1000L);
    long[][] intervals = new long[][] {
        {now, inOneWeek},
        {inOneWeek, inOneMonth},
        {inOneMonth, inOneYear}
    };
    for (long[] interval: intervals) {
      long candidate = findOpen(planId, closed, interval[0], interval[1]);
      if (candidate != Long.MAX_VALUE) return candidate;
    }
    return Long.MAX_VALUE;
  }

  private long findOpen(long planId, HashSet<Long> closed, long start, long end) {
    return findOpen(planId, closed, start, end, false);
  }

  private long findOpen(long planId, HashSet<Long> closed, long start, long end, boolean countPast) {
    long earliest = Long.MAX_VALUE;
    HashSet<Long> openIds = new HashSet<>();
    Uri.Builder builder = CalendarProviderProxy.INSTANCES_URI.buildUpon();
    ContentUris.appendId(builder, start);
    ContentUris.appendId(builder, end);
    try (Cursor instances = context.getContentResolver().query(builder.build(), null,
        CalendarContract.Instances.EVENT_ID + " = ?", new String[]{String.valueOf(planId)},
        CalendarContract.Instances.BEGIN + " ASC")) {
      if (instances != null) {
        int begin = instances.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN);
        while (instances.moveToNext()) {
          long candidate = instances.getLong(begin);
          if (candidate >= start && candidate < end && !closed.contains(CalendarProviderProxy.calculateId(candidate))) {
            if (!countPast) return candidate;
            earliest = Math.min(earliest, candidate);
            openIds.add(CalendarProviderProxy.calculateId(candidate));
          }
        }
      }
    }
    if (countPast) overdueCounts.put(planId, openIds.size());
    return earliest;
  }

  @Override
  public int getColumnIndexOrThrow(String columnName) throws IllegalArgumentException {
    int result = getColumnIndex(columnName);
    if (result > -1) return result;
    throw new IllegalArgumentException(columnName + " not found");
  }

  @Override
  public int getColumnIndex(String columnName) {
    int result;
    if (columnName.equals("arthvexa_overdue_count")) return getColumnCount() + 4;
    if (columnName.equals("arthvexa_overdue_date")) return getColumnCount() + 3;
    if (columnName.equals("arthvexa_next_occurrence_millis")) return getColumnCount() + 2;
    if (columnName.equals("arthvexa_next_occurrence")) {
      return getColumnCount() + 1;
    }
    if (columnName.equals(KEY_PLAN_INFO)) {
      result = getColumnCount();
    } else {
      result = super.getColumnIndex(columnName);
    }
    return result;
  }

  @Override
  public String getColumnName(int columnIndex) {
    if (columnIndex == getColumnCount() + 4) return "arthvexa_overdue_count";
    if (columnIndex == getColumnCount() + 3) return "arthvexa_overdue_date";
    if (columnIndex == getColumnCount() + 2) return "arthvexa_next_occurrence_millis";
    if (columnIndex == getColumnCount() + 1) return "arthvexa_next_occurrence";
    if (columnIndex == getColumnCount()) {
      return KEY_PLAN_INFO;
    }
    return super.getColumnName(columnIndex);
  }

  @Override
  public String getString(int columnIndex) {
    if (columnIndex == getColumnCount() + 4) {
      Integer count = overdueCounts.get(getLong(getColumnIndex(KEY_PLANID)));
      return count == null ? null : count.toString();
    }
    if (columnIndex == getColumnCount() + 3) {
      Long past = overdue.get(getLong(getColumnIndex(KEY_PLANID)));
      return past == null ? null : java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(new java.util.Date(past));
    }
    if (columnIndex == getColumnCount() + 2) {
      Long next = upcoming.get(getLong(getColumnIndex(KEY_PLANID)));
      return next == null || next == Long.MAX_VALUE ? null : next.toString();
    }
    if (columnIndex == getColumnCount() + 1) {
      Long next = upcoming.get(getLong(getColumnIndex(KEY_PLANID)));
      return next == null || next == Long.MAX_VALUE ? null : java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(new java.util.Date(next));
    }
    if (columnIndex == getColumnCount()) {
      return planInfo.get(getLong(getColumnIndex(KEY_PLANID)));
    }
    return super.getString(columnIndex);
  }

  @Override
  public boolean isNull(int columnIndex) {
    if (columnIndex == getColumnCount() || columnIndex == getColumnCount() + 1 || columnIndex == getColumnCount() + 2 || columnIndex == getColumnCount() + 3 || columnIndex == getColumnCount() + 4) {
      return getString(columnIndex) == null;
    }
    return super.isNull(columnIndex);
  }

  @Override
  protected int getMappedPosition(int pos) {
    return (shouldSortByNextInstance) ? sortedPositions.get(pos) : pos;
  }
}
