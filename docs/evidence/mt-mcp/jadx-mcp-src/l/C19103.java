package l;
/* compiled from: TIMC */
/* renamed from: l.ᩴ۫᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C19103 extends l.AbstractC18849 {

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f66377;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f66378;

    public C19103(l.C8731 c8731, java.lang.String str) {
        this.f66378 = c8731;
        this.f66377 = str;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_" + this.f66377;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "APK " + this.f66377.replace('_', ' ');
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        java.lang.String str = this.f66377;
        return object.add("readOnlyHint", str.equals(com.umeng.commonsdk.internal.c.h)).add("destructiveHint", (str.equals(com.umeng.commonsdk.internal.c.h) || str.equals("create_bytes")) ? false : true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        java.lang.String str;
        java.lang.String str2 = this.f66377;
        str2.getClass();
        char c = 65535;
        switch (str2.hashCode()) {
            case -2028117514:
                if (str2.equals("edit_bytes")) {
                    c = 0;
                    break;
                }
                break;
            case -1886154958:
                if (str2.equals("append_text")) {
                    c = 1;
                    break;
                }
                break;
            case 3540564:
                if (str2.equals(com.umeng.commonsdk.internal.c.h)) {
                    c = 2;
                    break;
                }
                break;
            case 1278889042:
                if (str2.equals("truncate_bytes")) {
                    c = 3;
                    break;
                }
                break;
            case 1642706694:
                if (str2.equals("append_bytes")) {
                    c = 4;
                    break;
                }
                break;
            case 1862932328:
                if (str2.equals("create_bytes")) {
                    c = 5;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                str = "Edit an existing ordinary APK entry: full rewrites all bytes; ranges inserts, deletes or replaces using original byte offsets. Use mt_apk_patch_bytes for equal-length SO patches with expected bytes.";
                break;
            case 1:
                str = "Append text to an existing ordinary APK entry in the specified encoding, without adding a BOM or newline. The entire original text must decode strictly. ISO-2022 and other stateful encodings are unsupported.";
                break;
            case 2:
                str = "Inspect an APK target and its available content operations. Missing targets return type=missing. Unknown size and time are null. Supported operations can still fail for invalid content or encoding.";
                break;
            case 3:
                str = "Keep the first size bytes of an existing ordinary APK entry. Size may be zero but cannot exceed the current length.";
                break;
            case 4:
                str = "Append hex bytes to an existing ordinary APK entry. No padding or separators are inserted.";
                break;
            case 5:
                str = "Create a missing ordinary APK entry from hex bytes. Existing targets are rejected.";
                break;
            default:
                throw new java.lang.IllegalStateException(str2);
        }
        return str.concat(str2.equals(com.umeng.commonsdk.internal.c.h) ? "" : " DEX, resources.arsc, AXML and directories are not writable with this tool.");
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id."));
        java.lang.String str = this.f66377;
        bin.mt.json.JSONObject add2 = add.add("editSessionId", l.C23286.m33517("string", str.equals(com.umeng.commonsdk.internal.c.h) ? "Edit session id; pass empty for the base APK." : "Non-empty edit session id returned by mt_apk_session_create.")).add("locator", l.C23286.m33517("string", str.equals(com.umeng.commonsdk.internal.c.h) ? "Exact zip_entry:, axml:, dex_class:, dex_method: or dex_field: locator." : "Exact zip_entry: locator for an ordinary APK entry."));
        if (!str.equals(com.umeng.commonsdk.internal.c.h) && !str.equals("create_bytes")) {
            add2.add("targetVersion", l.C23286.m33517("string", "Copy the opaque targetVersion from stat or read."));
        }
        if (str.equals("create_bytes") || str.equals("edit_bytes") || str.equals("append_bytes")) {
            add2.add("hex", l.C23286.m33517("string", "Even-length hex without separators, at most 1048576 bytes; empty allowed.".concat(str.equals("edit_bytes") ? " For ranges pass empty." : "")));
        }
        if (str.equals("edit_bytes")) {
            add2.add("mode", l.C23286.m33529("Full content or original-coordinate ranges.", "full", "ranges"));
            add2.add("edits", bin.mt.json.JSON.object().add("type", "array").add("description", "1..200 non-overlapping edits for ranges; empty for full. Replacement bytes total at most 1048576. Offsets cannot be shared.").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("byteOffset", l.C23286.m33517("integer", "Zero-based original byte offset; EOF permits insertion.")).add("deleteBytes", l.C23286.m33517("integer", "Bytes removed; 0 inserts.")), "string", "Replacement hex; empty deletes.", "replacementHex", "One original-coordinate edit.")));
        }
        if (str.equals("truncate_bytes")) {
            add2.add("size", l.C23286.m33517("integer", "Final byte size; 0..current size."));
        }
        if (str.equals("append_text")) {
            add2.add("writeText", l.C23286.m33517("string", "Text to append exactly; at most 524288 code points and 524288 encoded bytes."));
            add2.add("encoding", l.C23286.m33517("string", "Explicit encoding token copied from read_text."));
        }
        return l.C23286.m33523(add2, "Arguments for " + mo610());
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Normalized target locator."));
        java.lang.String str = this.f66377;
        if (str.equals(com.umeng.commonsdk.internal.c.h)) {
            add.add("type", l.C23286.m33529("Target type.", "file", "directory", "virtual", "missing")).add("size", l.C23286.m33520("integer", "Raw byte size; null when unknown.")).add("modifiedAt", l.C23286.m33520("string", "Modification time; null when unknown.")).add("targetVersion", l.C23286.m33520("string", "Opaque metadata-based version; null when missing. Metadata-preserving external changes may go undetected.")).add("supportedOperations", l.C23286.m33519("Supported content operations, subject to content validation."));
        } else {
            add.add("size", l.C23286.m33520("integer", "Byte size after writing; null when unknown.")).add("targetVersion", l.C23286.m33517("string", "Opaque target version after writing.")).add("changed", l.C23286.m33520(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether content changed; null if not determined. A successful result with null does not require retry.")).add("warnings", l.C23286.m33519("Write warnings; empty when none."));
            if (str.equals("append_text")) {
                add.add("encoding", l.C23286.m33517("string", "Encoding for subsequent text operations."));
            }
        }
        return l.C23286.m33526("Result for " + mo610(), l.C23286.m33523(add, "Target state after this call."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object(), "Error details.")), l.C23286.m33525("No automatic follow-up."));
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, bin.mt.json.JSON.object(), bin.mt.json.JSON.array());
    }

    /* JADX WARN: Removed duplicated region for block: B:56:0x0128  */
    /* JADX WARN: Removed duplicated region for block: B:57:0x0138  */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final l.C1611 mo616(final bin.mt.json.JSONObject r17) {
        /*
            Method dump skipped, instructions count: 353
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C19103.mo616(bin.mt.json.JSONObject):l.֫ۘ᩻");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m28826(java.lang.String str) {
        return l.C12385.m20279(str, "arguments", bin.mt.json.JSON.NULL, bin.mt.json.JSON.array(), bin.mt.json.JSON.object());
    }
}
