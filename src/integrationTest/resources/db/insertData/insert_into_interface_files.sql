DELETE FROM public.interface_files;
INSERT INTO
    public.interface_files
(
    interface_file_id,
    source,
    target,
    type,
    opal_domain,
    file_name,
    filestore_uuid,
    checksum,
    status,
    created_datetime,
    errors,
    created_by,
    business_unit_id
)
VALUES
    -- valid bteckoh report
    (1, 'BTECKOH_REPORT', 'BTECKOH_REPORT', 'SOURCE',
     'FILE_HANDLER', '', '0f664b85-a5df-4600-9bb3-3b7092ab8718', null,
     'SUCCESS', '2023-06-01T10:00:00', null, -1, ARRAY [01]),

    -- valid caps report
    (2, 'CAPS_REPORT', 'CAPS_REPORT', 'SOURCE',
     'FILE_HANDLER', '', '73c21773-6f49-438d-a760-78f0ffbedf0d', null,
     'SUCCESS', NOW(), null, -1, ARRAY [01]),

    -- invalid report
    (3, 'CAPS_REPORT', 'CAPS_REPORT', 'SOURCE',
     'FILE_HANDLER', '', 'cc4e81fe-364b-44c2-9d41-ca14fd50834f', null,
     'FAILED', NOW(), null, -1, ARRAY [01]),

    -- report with missing blob
    (4, 'BTECKOH_REPORT', 'BTECKOH_REPORT', 'SOURCE',
     'FILE_HANDLER', '', 'b5fed320-1ad1-47f5-8786-91ba31f1604d', null,
     'SUCCESS', NOW(), null, -1, ARRAY [03]),

    (10, 'CAPS_REPORT', 'OPAL', 'SOURCE',
     'FINES', 'CAPS-1.xml', '4fb23a4c-c218-4eb6-ac8b-554480ac9805', null,
     'INGESTED', CURRENT_TIMESTAMP, null, -1, ARRAY [01, 02, 03]),

    (11, 'CAPS_REPORT', 'OPAL', 'SOURCE',
     'MAINTENANCE', 'CAPS-2.xml', '1b1ef8a3-f722-41de-95b0-fe9cfc3b0922', null,
     'SUCCESS', CURRENT_TIMESTAMP, null, -1, ARRAY [01, 02]),

    (12, 'BTECKOH_REPORT', 'OPAL', 'SOURCE',
     'FINES', '2498-Payments-Report-Daily.xlsx', '68b49e2d-74fb-4e26-b068-57efeb33a771', null,
     'SUCCESS', CURRENT_TIMESTAMP, null, -1, ARRAY [01, 02]),

    (13, 'BTECKOH_REPORT', 'OPAL', 'SOURCE',
     'FILE_HANDLER', '2500-Payments-Report-Daily.xlsx', 'a5695e1e-bd9f-4a5b-ae15-9deeed2d1384', null,
     'FAILED', to_timestamp('2026-01-04 12:30:00', 'YYYY-MM-DD HH24:MI:SS'),
     '{"error":"malformed xlsx"}', -1, ARRAY [02]),

    (14, 'CAPS_REPORT', 'OPAL', 'SOURCE_JSON',
     'FINES', 'CAPS-1.xml', '7359bcfb-1208-4791-884b-ed177c507fd0', null,
     'INGESTED', CURRENT_TIMESTAMP, null, -1, ARRAY [01, 02, 03]),

    (15, 'CAPS_REPORT', 'OPAL', 'TRANSFORMED_JSON',
     'MAINTENANCE', 'CAPS-2.xml', 'ee977bd9-4c3d-40b2-8f32-ac1f466f9aba', null,
     'SUCCESS', CURRENT_TIMESTAMP, null, -1, ARRAY [01, 02]),

    -- viewable source excluded because its failed attempt was superseded
    (16, 'CAPS_REPORT', 'OPAL', 'SOURCE',
     'FILE_HANDLER', 'caps-failed-superseded.xml', 'a7e26215-23f5-4fa7-9e8c-cc3935e0eb15', null,
     'FAILED_SUPERSEDED', CURRENT_TIMESTAMP, null, -1, ARRAY [01]),

    -- viewable source excluded because the file is a duplicate
    (17, 'CAPS_REPORT', 'OPAL', 'SOURCE',
     'FILE_HANDLER', 'caps-duplicate.xml', 'fc106f6f-915b-421c-919a-717e94b73690', null,
     'DUPLICATE', CURRENT_TIMESTAMP, null, -1, ARRAY [01]),

    -- viewable source excluded because the file was superseded
    (18, 'CAPS_REPORT', 'OPAL', 'SOURCE',
     'FILE_HANDLER', 'caps-superseded.xml', '34f7d56f-54d5-4368-ad18-2e0a8371457e', null,
     'SUPERSEDED', CURRENT_TIMESTAMP, null, -1, ARRAY [01]),

    -- successful file excluded because its source is not viewable
    (19, 'VPFPO', 'OPAL', 'SOURCE',
     'FILE_HANDLER', 'vpfpo-success.xml', 'e411671e-a2bd-480e-9d83-81a1c1f0c521', null,
     'SUCCESS', CURRENT_TIMESTAMP, null, -1, ARRAY [01]),

    -- SOURCE_JSON included in the non-viewable results because it is a duplicate
    (20, 'CAPS_REPORT', 'OPAL', 'SOURCE_JSON',
     'FILE_HANDLER', 'caps-duplicate.json', '92be2dbd-3b37-44e0-b54d-639855ad33f7', null,
     'DUPLICATE', CURRENT_TIMESTAMP, null, -1, ARRAY [01]),

    (21, 'ANT_CSV', 'OPAL', 'SOURCE',
     'FILE_HANDLER', 'ant.csv', '3634baad-7ea7-4b50-9c04-ae56942b2428', null,
     'SUCCESS', CURRENT_TIMESTAMP, null, -1, ARRAY [01]);
