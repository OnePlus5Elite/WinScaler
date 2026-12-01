#define _GNU_SOURCE
#include <dlfcn.h>
#include <stdlib.h>
#include <sys/syscall.h>
#include <sys/time.h>
#include <time.h>
#include <unistd.h>

static time_t frozen_epoch;

__attribute__((constructor)) static void fakeclock_init(void)
{
    const char *value = getenv("YURN_GTA_FIXED_TIME_EPOCH");
    if (value && *value) frozen_epoch = (time_t)strtoll(value, NULL, 10);
}

static int is_wall_clock(clockid_t clock_id)
{
    if (clock_id == CLOCK_REALTIME) return 1;
#ifdef CLOCK_REALTIME_COARSE
    if (clock_id == CLOCK_REALTIME_COARSE) return 1;
#endif
    return 0;
}

int clock_gettime(clockid_t clock_id, struct timespec *result)
{
    if (frozen_epoch && is_wall_clock(clock_id)) {
        result->tv_sec = frozen_epoch;
        result->tv_nsec = 0;
        return 0;
    }

    typedef int (*clock_gettime_fn)(clockid_t, struct timespec *);
    static clock_gettime_fn next_clock_gettime;
    if (!next_clock_gettime) next_clock_gettime = (clock_gettime_fn)dlsym(RTLD_NEXT, "clock_gettime");
    if (next_clock_gettime) return next_clock_gettime(clock_id, result);
    return (int)syscall(SYS_clock_gettime, clock_id, result);
}

int gettimeofday(struct timeval *result, struct timezone *zone)
{
    if (frozen_epoch && result) {
        result->tv_sec = frozen_epoch;
        result->tv_usec = 0;
        return 0;
    }

    typedef int (*gettimeofday_fn)(struct timeval *, struct timezone *);
    static gettimeofday_fn next_gettimeofday;
    if (!next_gettimeofday) next_gettimeofday = (gettimeofday_fn)dlsym(RTLD_NEXT, "gettimeofday");
    if (next_gettimeofday) return next_gettimeofday(result, zone);
    return (int)syscall(SYS_gettimeofday, result, zone);
}

time_t time(time_t *result)
{
    if (frozen_epoch) {
        if (result) *result = frozen_epoch;
        return frozen_epoch;
    }

    typedef time_t (*time_fn)(time_t *);
    static time_fn next_time;
    if (!next_time) next_time = (time_fn)dlsym(RTLD_NEXT, "time");
    if (next_time) return next_time(result);
    struct timespec now;
    if (syscall(SYS_clock_gettime, CLOCK_REALTIME, &now) != 0) return (time_t)-1;
    if (result) *result = now.tv_sec;
    return now.tv_sec;
}
