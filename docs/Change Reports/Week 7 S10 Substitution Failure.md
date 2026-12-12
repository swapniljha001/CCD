# Week 7 - S10: A substitution failure, explained (#10)

**Issue:** #10 (Explain a substitution failure, SOLID)
**Branch:** `10_MS_S10_substitution_failure`
**Files:** this document only. No chess code changed.

## The example: java.sql.Timestamp and java.util.Date

`java.sql.Timestamp` extends `java.util.Date`. It adds a separate nanoseconds field, because a SQL timestamp is more precise than a millisecond. That one extra field is enough to break the parent's contract.

## What we ran

Java 11, two objects that stand for the same instant:

```java
Date d = new Date(1000);
Timestamp t = new Timestamp(1000);

d.equals(t);   // true
t.equals(d);   // false
d.getTime();   // 1000
t.getTime();   // 1000
```

Both objects return the same `getTime()`, and `Date.equals` says the two are equal. The same comparison the other way round says they are not.

The same thing in a collection, which is where it costs a program:

```java
Set<Date> set = new HashSet<>();
set.add(d);
set.contains(d);   // true
set.contains(t);   // false

Map<Date, String> map = new HashMap<>();
map.put(d, "stored under the Date");
map.get(t);        // null
```

And with a fractional second, the split shows inside `Timestamp` itself: `t.setNanos(1500)` leaves `d.equals(t)` true and `t.equals(d)` false, and two timestamps with the same millisecond but different nanos are not equal to each other either.

## The rule in plain words

`equals` has to be symmetric. If `a.equals(b)` is true, then `b.equals(a)` must be true as well; otherwise "equal" depends on which object you ask, and every piece of code that compares two objects gets a different answer depending on the order it happens to use.

## Why this is a substitution failure

A `Timestamp` is a `Date`, so any method that takes a `Date` can be handed one. Code written against `Date` is allowed to rely on the `Date` promise: two dates are equal exactly when `getTime()` is the same. Give that code a `Timestamp` and the promise no longer holds. A lookup in a `HashMap` keyed by `Date` misses, a `List.remove(date)` leaves the element in place, and an assertion that compares a stored value with an incoming one passes or fails depending on which side is on the left. The subclass cannot stand in for the parent without changing what the program does, which is exactly what the Liskov substitution principle forbids.

## What the Java API says

- `java.sql.Timestamp`, class description: "The `Timestamp.equals(Object)` method never returns `true` when passed an object that isn't an instance of `java.sql.Timestamp`, because the nanos component of a date is unknown. As a result, the `Timestamp.equals(Object)` method is not symmetric with respect to the `java.util.Date.equals(Object)` method."
- `java.sql.Timestamp.equals(Object)`: "Note: This method is not symmetric with respect to the `equals(Object)` method in the base class."
- `java.util.Date.equals(Object)`: "Returns `true` if and only if the argument is not `null` and is a `Date` object that represents the same point in time, to the millisecond, as this object. Thus, two `Date` objects are equal if and only if the `getTime` method returns the same `long` value for both."
- The implementation shows why: `Timestamp.equals(Object)` returns `false` unless the argument is itself a `Timestamp`, and only then compares the nanos.

The JDK documents the break instead of fixing it, because the class is old and its behaviour cannot change without breaking existing programs.

## What it teaches

- A subclass may add state, but it must not narrow the parent's equality. If it has to compare more, that belongs in a method with its own name, not in `equals`.
- Composition is the safer shape: a timestamp as a `Date` plus a nanos field, with `equals` defined once, has no such problem. The modern `java.time` types are immutable and final for this reason.
- If a hierarchy cannot keep one meaning of equality, the type should be final, so nobody can be handed the subtype where the parent was promised.

## Checked in this repository

The same failure would matter here if a subclass of `Piece` broke a promise the base class makes. We looked at `Piece`, `Pawn`, `Rook`, `Knight`, `Bishop`, `Queen`, `King` and at `PromotionChooser` with `PawnPromotionWindow`, and found none: each subclass only narrows where a piece may go, which is what `attackSquares()` is for. The nearest candidate, `Pawn.promote(Piece)` throwing `UnsupportedOperationException`, is not an override at all, since `Piece` declares no `promote`, so it is dead code rather than a substitution failure. No chess code was changed for this document.
