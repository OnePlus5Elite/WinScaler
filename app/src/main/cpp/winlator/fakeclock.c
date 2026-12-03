#define _GNU_SOURCE
#include <dlfcn.h>
#include <errno.h>
#include <fcntl.h>
#include <stdatomic.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <strings.h>
#include <sys/mman.h>
#include <sys/stat.h>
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
static time_t start_epoch;
static _Atomic int64_t *activation_epoch;
static int (*next_clock_gettime)(clockid_t, struct timespec *);
static int (*next_gettimeofday)(struct timeval *, timezone_arg *);
static time_t (*next_time)(time_t *);

static int parse_epoch(const char *variable, time_t *result)
{
    const char *value = getenv(variable);
    if (!value || !*value) return 0;
    char *end;
    errno = 0;
    long long parsed = strtoll(value, &end, 10);
    if (errno || *end) return 0;
    *result = (time_t)parsed;
    return 1;
}

static int launches_gta(void)
{
    static const char *const loaders[] = {
        "box64", "wine", "wine64", "wine-preloader", "wine64-preloader"
    };
    static const char *const executables[] = {
        "playgtav.exe", "gtavlauncher.exe", "gta5.exe", "gtav.exe",
        "playgtav_be.exe", "gtav_be.exe", "gta5_be.exe"
    };
    // Wine's child loader receives the Windows program as an argument. An optional preloader
    // or Box64 wrapper can precede it. Inspect the first executable, not an argument to it.
    char arguments[4096];
    int fd = open("/proc/self/cmdline", O_RDONLY | O_CLOEXEC);
    if (fd < 0) return 0;
    ssize_t size = read(fd, arguments, sizeof(arguments));
    close(fd);
    if (size <= 0) return 0;

    const char *end = arguments + size;
    for (const char *argument = arguments; argument < end;) {
        const char *terminator = memchr(argument, '\0', end - argument);
        if (!terminator) break;
        const char *name = argument;
        for (const char *p = argument; p < terminator; ++p) {
            if (*p == '/' || *p == '\\') name = p + 1;
        }
        size_t loader = 0;
        while (loader < sizeof(loaders) / sizeof(*loaders) && strcmp(name, loaders[loader])) ++loader;
        if (loader == sizeof(loaders) / sizeof(*loaders)) {
            for (size_t i = 0; i < sizeof(executables) / sizeof(*executables); ++i) {
                if (!strcasecmp(name, executables[i])) return 1;
            }
            break;
        }
        argument = terminator + 1;
    }
    return 0;
}

__attribute__((constructor)) static void fakeclock_init(void)
{
    next_clock_gettime = dlsym(RTLD_NEXT, "clock_gettime");
    next_gettimeofday = dlsym(RTLD_NEXT, "gettimeofday");
    next_time = dlsym(RTLD_NEXT, "time");

    if (parse_epoch("YURN_GTA_TIME_OFFSET_SECONDS", &clock_offset)) return;

    const char *state = getenv("YURN_GTA_TIME_STATE");
    if (!state || !parse_epoch("YURN_GTA_TIME_START_EPOCH", &start_epoch)) return;
    int fd = open(state, O_RDWR | O_CLOEXEC);
    if (fd < 0) return;
    struct stat info;
    void *mapping = MAP_FAILED;
    if (fstat(fd, &info) == 0 && info.st_size == (off_t)sizeof(*activation_epoch)) {
        mapping = mmap(NULL, sizeof(*activation_epoch), PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0);
    }
    close(fd);
    if (mapping == MAP_FAILED) return;
    activation_epoch = mapping;

    if (atomic_load_explicit(activation_epoch, memory_order_relaxed) != 0 || !launches_gta()) return;
    struct timespec now;
    if (syscall(SYS_clock_gettime, CLOCK_REALTIME, &now) != 0) return;
    int64_t expected = 0;
    if (atomic_compare_exchange_strong_explicit(activation_epoch, &expected, now.tv_sec,
                                                 memory_order_relaxed, memory_order_relaxed)) {
        static const char message[] = "[YurNLator] GTA V wall clock activated in the running Wine session\n";
        write(STDERR_FILENO, message, sizeof(message) - 1);
    }
}

static time_t current_offset(void)
{
    if (!activation_epoch) return clock_offset;
    int64_t real_start = atomic_load_explicit(activation_epoch, memory_order_relaxed);
    return real_start ? start_epoch - real_start : 0;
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
    if (status == 0 && is_wall_clock(clock_id)) result->tv_sec += current_offset();
    return status;
}

static void offset_timeval(struct timeval *result)
{
    if (result) result->tv_sec += current_offset();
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

    now += current_offset();
    if (result) *result = now;
    return now;
}
