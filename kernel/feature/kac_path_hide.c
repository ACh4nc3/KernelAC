#include <asm/unistd.h>
#include <linux/cred.h>
#include <linux/dcache.h>
#include <linux/errno.h>
#include <linux/file.h>
#include <linux/fs.h>
#include <linux/ioprio.h>
#include <linux/mutex.h>
#include <linux/namei.h>
#include <linux/path.h>
#include <linux/printk.h>
#include <linux/resource.h>
#include <linux/sched.h>
#include <linux/slab.h>
#include <linux/string.h>
#include <linux/types.h>

#include "arch.h"
#include "feature/kac_path_hide.h"
#include "hook/lsm_hook.h"
#include "hook/syscall_hook.h"
#include "infra/symbol_resolver.h"
#include "klog.h" // IWYU pragma: keep
#include "manager/manager_identity.h"
#include "policy/allowlist.h"

#define KAC_MAX_HIDDEN_INODES 16
#define KAC_MAX_HIDDEN_UIDS 128
#define KAC_HIDDEN_UIDS_FILE "/data/adb/kac/hidden_uids.txt"

struct kac_hidden_inode {
    const struct super_block *sb;
    unsigned long ino;
};

static DEFINE_MUTEX(kac_path_hide_lock);
static struct kac_hidden_inode kac_hidden_inodes[KAC_MAX_HIDDEN_INODES];
static int kac_hidden_count __read_mostly = 0;
static uid_t kac_hidden_uids[KAC_MAX_HIDDEN_UIDS];
static int kac_hidden_uid_count __read_mostly = 0;
static bool kac_path_hide_hooks_active __read_mostly = false;
static bool kac_prio_hooks_active __read_mostly = false;

/*
 * Vendor/system Tencent Soter service files.
 * On unlocked-BL devices where hardware Soter keys are invalidated, hiding these
 * files solely from isolated app UIDs (while leaving init, system, soterserver,
 * and payment apps untouched) ensures clean environment isolation without
 * hooking or spoofing any application.
 */
static const char *const kac_soter_paths[] = {
    "/vendor/bin/hw/vendor.qti.hardware.soter-service",
    "/vendor/etc/init/vendor.qti.hardware.soter-service.rc",
    "/vendor/etc/vintf/manifest/vendor.qti.hardware.soter-service.xml",
    "/vendor/lib64/vendor.qti.hardware.soter-V1-ndk.so",
    "/vendor/lib64/libsoter.so",
    "/odm/bin/hw/vendor.qti.hardware.soter-service",
    "/system_ext/app/SoterService",
    "/system_ext/app/SoterService/SoterService.apk",
    "/system/app/SoterService",
    "/system/app/SoterService/SoterService.apk",
};

typedef int (*kac_inode_permission_fn_t)(struct inode *inode, int mask);
typedef int (*kac_inode_getattr_fn_t)(const struct path *path);

static int kac_my_inode_permission(struct inode *inode, int mask);
static int kac_my_inode_getattr(const struct path *path);

static struct ksu_lsm_hook kac_inode_permission_hook =
    KSU_LSM_HOOK_INIT(inode_permission, "selinux_inode_permission", kac_my_inode_permission, 0);

static struct ksu_lsm_hook kac_inode_getattr_hook =
    KSU_LSM_HOOK_INIT(inode_getattr, "selinux_inode_getattr", kac_my_inode_getattr, 0);

/*
 * Targeted cross-UID priority syscall isolation:
 * Only returns -ESRCH when an isolated app probes UIDs that are genuinely hidden
 * (KernelAC Manager, root-granted apps, or UIDs listed in /data/adb/kac/hidden_uids.txt).
 * System UIDs (< 10000), parent app UIDs, and normal visible apps always return
 * authentic kernel priority values, avoiding generic Fgetpriority behavioral signatures.
 */
static syscall_fn_t orig_sys_getpriority;
static syscall_fn_t orig_sys_setpriority;
static syscall_fn_t orig_sys_ioprio_get;
static syscall_fn_t orig_sys_ioprio_set;

static inline bool kac_is_hidden_uid(uid_t uid)
{
    int count = READ_ONCE(kac_hidden_uid_count);
    int i;

    for (i = 0; i < count; i++) {
        if (unlikely(kac_hidden_uids[i] == uid))
            return true;
    }
    return false;
}

static bool kac_should_block_uid_probe(int who)
{
    uid_t cur_uid = current_uid().val;
    uid_t target_uid;

    if (likely(!is_appuid(cur_uid) && !is_isolated_process(cur_uid)))
        return false;

    /* Never interfere with system UIDs (< 10000) or self queries (who <= 0) */
    if (who < FIRST_APPLICATION_UID)
        return false;

    target_uid = (uid_t)who;
    if (target_uid == cur_uid)
        return false;

    if (!is_isolated_process(cur_uid) && !ksu_uid_should_umount(cur_uid))
        return false;

    if (ksu_is_manager_appid_valid() && (target_uid % PER_USER_RANGE) == ksu_get_manager_appid())
        return true;

    if (ksu_is_uid_granted_root(target_uid))
        return true;

    if (kac_is_hidden_uid(target_uid))
        return true;

    return false;
}

#ifdef __NR_getpriority
static long kac_sys_getpriority(const struct pt_regs *regs)
{
    int which = (int)PT_REGS_SYSCALL_PARM1(regs);
    int who = (int)PT_REGS_PARM2(regs);

    if (unlikely(which == PRIO_USER && kac_should_block_uid_probe(who)))
        return -ESRCH;

    return orig_sys_getpriority(regs);
}
#endif

#ifdef __NR_setpriority
static long kac_sys_setpriority(const struct pt_regs *regs)
{
    int which = (int)PT_REGS_SYSCALL_PARM1(regs);
    int who = (int)PT_REGS_PARM2(regs);

    if (unlikely(which == PRIO_USER && kac_should_block_uid_probe(who)))
        return -ESRCH;

    return orig_sys_setpriority(regs);
}
#endif

#ifdef __NR_ioprio_get
static long kac_sys_ioprio_get(const struct pt_regs *regs)
{
    int which = (int)PT_REGS_SYSCALL_PARM1(regs);
    int who = (int)PT_REGS_PARM2(regs);

    if (unlikely(which == IOPRIO_WHO_USER && kac_should_block_uid_probe(who)))
        return -ESRCH;

    return orig_sys_ioprio_get(regs);
}
#endif

#ifdef __NR_ioprio_set
static long kac_sys_ioprio_set(const struct pt_regs *regs)
{
    int which = (int)PT_REGS_SYSCALL_PARM1(regs);
    int who = (int)PT_REGS_PARM2(regs);

    if (unlikely(which == IOPRIO_WHO_USER && kac_should_block_uid_probe(who)))
        return -ESRCH;

    return orig_sys_ioprio_set(regs);
}
#endif

static void kac_load_hidden_uids_locked(void)
{
    struct file *fp;
    char *buf;
    loff_t pos = 0;
    ssize_t nread;
    int count = 0;
    ssize_t i = 0;

    fp = filp_open(KAC_HIDDEN_UIDS_FILE, O_RDONLY, 0);
    if (IS_ERR(fp))
        return;

    buf = kmalloc(4096, GFP_KERNEL);
    if (!buf) {
        filp_close(fp, NULL);
        return;
    }

    nread = kernel_read(fp, buf, 4095, &pos);
    filp_close(fp, NULL);
    if (nread <= 0) {
        kfree(buf);
        return;
    }
    buf[nread] = '\0';

    while (i < nread && count < KAC_MAX_HIDDEN_UIDS) {
        unsigned long val = 0;
        bool has_digits = false;

        while (i < nread && (buf[i] == ' ' || buf[i] == '\t' || buf[i] == '\r' || buf[i] == '\n'))
            i++;
        while (i < nread && buf[i] >= '0' && buf[i] <= '9') {
            val = val * 10 + (unsigned long)(buf[i] - '0');
            has_digits = true;
            i++;
        }
        while (i < nread && buf[i] != '\n')
            i++;

        if (has_digits && val >= FIRST_APPLICATION_UID) {
            int j;
            bool dup = false;
            uid_t uid = (uid_t)val;

            for (j = 0; j < count; j++) {
                if (kac_hidden_uids[j] == uid) {
                    dup = true;
                    break;
                }
            }
            if (!dup)
                kac_hidden_uids[count++] = uid;
        }
    }

    kfree(buf);
    smp_wmb();
    WRITE_ONCE(kac_hidden_uid_count, count);
    pr_info("kac_path_hide: loaded %d targeted hidden UID(s)\n", count);
}

static void kac_install_prio_hooks_locked(void)
{
    if (kac_prio_hooks_active || !ksu_syscall_table)
        return;

#ifdef __NR_getpriority
    ksu_syscall_table_hook(__NR_getpriority, kac_sys_getpriority, &orig_sys_getpriority);
#endif
#ifdef __NR_setpriority
    ksu_syscall_table_hook(__NR_setpriority, kac_sys_setpriority, &orig_sys_setpriority);
#endif
#ifdef __NR_ioprio_get
    ksu_syscall_table_hook(__NR_ioprio_get, kac_sys_ioprio_get, &orig_sys_ioprio_get);
#endif
#ifdef __NR_ioprio_set
    ksu_syscall_table_hook(__NR_ioprio_set, kac_sys_ioprio_set, &orig_sys_ioprio_set);
#endif
    kac_prio_hooks_active = true;
    pr_info("kac_path_hide: targeted cross-UID priority isolation hooks active\n");
}

static void kac_remove_prio_hooks_locked(void)
{
    if (!kac_prio_hooks_active)
        return;

#ifdef __NR_ioprio_set
    ksu_syscall_table_unhook(__NR_ioprio_set);
#endif
#ifdef __NR_ioprio_get
    ksu_syscall_table_unhook(__NR_ioprio_get);
#endif
#ifdef __NR_setpriority
    ksu_syscall_table_unhook(__NR_setpriority);
#endif
#ifdef __NR_getpriority
    ksu_syscall_table_unhook(__NR_getpriority);
#endif
    kac_prio_hooks_active = false;
}

static inline bool kac_is_hidden_inode_match(const struct inode *inode)
{
    int count = READ_ONCE(kac_hidden_count);
    const struct super_block *sb;
    unsigned long ino;
    int i;

    if (likely(count <= 0 || !inode))
        return false;

    sb = inode->i_sb;
    ino = inode->i_ino;

    for (i = 0; i < count; i++) {
        if (unlikely(kac_hidden_inodes[i].ino == ino && kac_hidden_inodes[i].sb == sb))
            return true;
    }
    return false;
}

static bool kac_should_hide_for_current(void)
{
    uid_t uid = current_uid().val;
    const char *comm;

    if (likely(!is_appuid(uid) && !is_isolated_process(uid)))
        return false;

    if (!is_isolated_process(uid) && !ksu_uid_should_umount(uid))
        return false;

    /* Preserve soterserver itself and major payment apps */
    comm = current->comm;
    if (strstr(comm, "soterserver") || strstr(comm, "tencent.mm") || strstr(comm, "AlipayGphone"))
        return false;

    return true;
}

static int kac_my_inode_permission(struct inode *inode, int mask)
{
    if (unlikely(kac_is_hidden_inode_match(inode)) && kac_should_hide_for_current())
        return -ENOENT;

    return ((kac_inode_permission_fn_t)kac_inode_permission_hook.original)(inode, mask);
}

static int kac_my_inode_getattr(const struct path *path)
{
    if (path && path->dentry && unlikely(kac_is_hidden_inode_match(d_backing_inode(path->dentry))) &&
        kac_should_hide_for_current())
        return -ENOENT;

    return ((kac_inode_getattr_fn_t)kac_inode_getattr_hook.original)(path);
}

static void kac_resolve_hidden_paths(void)
{
    int count = 0;
    size_t i;

    for (i = 0; i < ARRAY_SIZE(kac_soter_paths) && count < KAC_MAX_HIDDEN_INODES; i++) {
        struct path p;
        struct inode *inode;
        int j;
        bool dup = false;

        if (kern_path(kac_soter_paths[i], 0, &p) != 0)
            continue;

        inode = d_backing_inode(p.dentry);
        if (inode && inode->i_sb) {
            for (j = 0; j < count; j++) {
                if (kac_hidden_inodes[j].ino == inode->i_ino && kac_hidden_inodes[j].sb == inode->i_sb) {
                    dup = true;
                    break;
                }
            }
            if (!dup) {
                kac_hidden_inodes[count].sb = inode->i_sb;
                kac_hidden_inodes[count].ino = inode->i_ino;
                count++;
                pr_info("kac_path_hide: indexed %s (ino=%lu)\n", kac_soter_paths[i], inode->i_ino);
            }
        }
        path_put(&p);
    }

    smp_wmb();
    WRITE_ONCE(kac_hidden_count, count);
    pr_info("kac_path_hide: active for %d Soter inode(s)\n", count);
}

void kac_path_hide_handle_post_fs_data(void)
{
    int ret;

    mutex_lock(&kac_path_hide_lock);
    kac_load_hidden_uids_locked();
    kac_install_prio_hooks_locked();
    kac_resolve_hidden_paths();

    if (kac_hidden_count <= 0 || kac_path_hide_hooks_active) {
        mutex_unlock(&kac_path_hide_lock);
        return;
    }

    /* Resolve original SELinux hook targets before publishing replacement hooks */
    kac_inode_permission_hook.original = ksu_resolve_symbol_for_functable_hook("selinux_inode_permission");
    kac_inode_getattr_hook.original = ksu_resolve_symbol_for_functable_hook("selinux_inode_getattr");
    if (!kac_inode_permission_hook.original || !kac_inode_getattr_hook.original) {
        pr_warn("kac_path_hide: failed to resolve selinux inode hooks, skipping\n");
        WRITE_ONCE(kac_hidden_count, 0);
        mutex_unlock(&kac_path_hide_lock);
        return;
    }

    ret = ksu_lsm_hook(&kac_inode_permission_hook);
    if (ret) {
        pr_err("kac_path_hide: inode_permission hook failed: %d\n", ret);
        WRITE_ONCE(kac_hidden_count, 0);
        mutex_unlock(&kac_path_hide_lock);
        return;
    }

    ret = ksu_lsm_hook(&kac_inode_getattr_hook);
    if (ret) {
        pr_err("kac_path_hide: inode_getattr hook failed: %d\n", ret);
        ksu_lsm_unhook(&kac_inode_permission_hook);
        WRITE_ONCE(kac_hidden_count, 0);
        mutex_unlock(&kac_path_hide_lock);
        return;
    }

    kac_path_hide_hooks_active = true;
    pr_info("kac_path_hide: LSM inode hooks installed cleanly\n");
    mutex_unlock(&kac_path_hide_lock);
}

void kac_path_hide_reload_uids(void)
{
    mutex_lock(&kac_path_hide_lock);
    kac_load_hidden_uids_locked();
    mutex_unlock(&kac_path_hide_lock);
}

void kac_path_hide_init(void)
{
    pr_info("kac_path_hide: initialized (awaiting post-fs-data)\n");
}

void kac_path_hide_exit(void)
{
    mutex_lock(&kac_path_hide_lock);
    kac_remove_prio_hooks_locked();
    WRITE_ONCE(kac_hidden_uid_count, 0);
    WRITE_ONCE(kac_hidden_count, 0);
    if (kac_path_hide_hooks_active) {
        ksu_lsm_unhook(&kac_inode_getattr_hook);
        ksu_lsm_unhook(&kac_inode_permission_hook);
        kac_path_hide_hooks_active = false;
    }
    mutex_unlock(&kac_path_hide_lock);
}
