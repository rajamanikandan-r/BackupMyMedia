"""
Backfill file_size for Firestore image records that lack it.
Reads sizes from GCS object metadata (one bucket listing, no downloads).
The GCS object name is originals/<doc id>.

Credentials: service account key at KEY_PATH if it exists, otherwise the
active `gcloud auth print-access-token` login.

    python backfill_file_size.py --dry-run   # report only
    python backfill_file_size.py             # write file_size
"""
import argparse
import os
import subprocess

from google.cloud import firestore, storage

PROJECT_ID = "life-begins-at-40"
BUCKET_NAME = "lb40-bucket"
DATABASE = "media-metadata"
KEY_PATH = os.environ.get("KEY_PATH", "life-begins-at-40-a0cf724dc4fe.json")


def get_clients():
    if os.path.exists(KEY_PATH):
        return (
            storage.Client.from_service_account_json(KEY_PATH),
            firestore.Client.from_service_account_json(
                KEY_PATH, project=PROJECT_ID, database=DATABASE
            ),
        )
    from google.oauth2.credentials import Credentials
    token = subprocess.check_output(
        ["gcloud", "auth", "print-access-token"], text=True
    ).strip()
    creds = Credentials(token)
    return (
        storage.Client(project=PROJECT_ID, credentials=creds),
        firestore.Client(project=PROJECT_ID, database=DATABASE, credentials=creds),
    )


def backfill(dry_run):
    storage_client, db = get_clients()

    sizes = {}
    for blob in storage_client.list_blobs(BUCKET_NAME, prefix="originals/"):
        sizes[blob.name[len("originals/"):]] = blob.size
    print(f"{len(sizes)} originals listed in GCS")

    batch = db.batch()
    pending = updated = no_blob = already = 0
    for doc in db.collection("images").select(["file_size", "deleted"]).stream():
        data = doc.to_dict()
        if data.get("deleted") or data.get("file_size") is not None:
            already += 1
            continue
        size = sizes.get(doc.id)
        if size is None:
            no_blob += 1
            continue
        updated += 1
        if not dry_run:
            batch.update(doc.reference, {"file_size": size})
            pending += 1
            if pending == 500:  # Firestore batch limit
                batch.commit()
                batch = db.batch()
                pending = 0
    if pending:
        batch.commit()

    verb = "would update" if dry_run else "updated"
    print(f"{verb} {updated}; no GCS object for {no_blob}; skipped (already set/deleted) {already}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--dry-run", action="store_true")
    backfill(parser.parse_args().dry_run)
