#define _GNU_SOURCE
#include <dlfcn.h>
#include <errno.h>
#include <stdlib.h>
#include <sys/syscall.h>
#include <sys/time.h>
#include <time.h>
#include <unistd.h>

#ifdef __ANDROID__
typedef struct timezone timezone_arg;
#else
typedef void timezone_arg;
#endif

static time_t clock_offset;
static int (*next_clock_gettime)(clockid_t, struct timespec *);
static int (*next_gettimeofday)(struct timeval *, timezone_arg *);
static time_t (*next_time)(time_t *);

__attribute__((constructor)) static void fakeclock_init(void)
{
    next_clock_gettime = dlsym(RTLD_NEXT, "clock_gettime");
    next_gettimeofday = dlsym(RTLD_NEXT, "gettimeofday");
    next_time = dlsym(RTLD_NEXT, "time");

    // Every process in the launch chain uses the same offset and keeps its clock ticking.
    const char *value = getenv("YURN_GTA_TIME_OFFSET_SECONDS");
    if (value && *value) {
        char *end;
        errno = 0;
        long long offset = strtoll(value, &end, 10);
        if (!errno && end != value && *end == '\0') clock_offset = (time_t)offset;
    }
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
    int status = next_clock_gettime ? next_clock_gettime(clock_id, result) :
                                      (int)syscall(SYS_clock_gettime, clock_id, result);
    if (status == 0 && is_wall_clock(clock_id)) result->tv_sec += clock_offset;
    return status;
}

static void offset_timeval(struct timeval *result)
{
    if (result) result->tv_sec += clock_offset;
}

int gettimeofday(struct timeval *result, timezone_arg *zone)
{
    int status = next_gettimeofday ? next_gettimeofday(result, zone) :
                                     (int)syscall(SYS_gettimeofday, result, zone);
    if (status == 0) offset_timeval(result);
    return status;
}

time_t time(time_t *result)
{
    time_t now;
    if (next_time) {
        now = next_time(NULL);
        if (now == (time_t)-1) return now;
    } else {
        struct timespec ts;
        if (syscall(SYS_clock_gettime, CLOCK_REALTIME, &ts) != 0) return (time_t)-1;
        now = ts.tv_sec;
    }

    now += clock_offset;
    if (result) *result = now;
    return now;
}
