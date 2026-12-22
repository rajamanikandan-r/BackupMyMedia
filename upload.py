import hashlib
import os
import argparse
import io
import mimetypes
import re
import shutil
import subprocess
import tempfile
from datetime import datetime
from google.cloud import storage, firestore
from PIL import Image
from PIL.ExifTags import TAGS
from tqdm import tqdm

# --- CONFIGURATION ---
PROJECT_ID = "life-begins-at-40"
BUCKET_NAME = "lb40-bucket"
KEY_PATH = "life-begins-at-40-a0cf724dc4fe.json"

# --- INITIALIZATION ---
storage_client = storage.Client.from_service_account_json(KEY_PATH)
db = firestore.Client.from_service_account_json(
    KEY_PATH, project=PROJECT_ID, database="media-metadata"
)

def get_exif_data(path):
    try:
        img = Image.open(path)
        exif_data = {}
        info = img._getexif()
        if info:
            for tag, value in info.items():
                decoded = TAGS.get(tag, tag)
                if decoded in ['Make', 'Model', 'DateTimeOriginal']:
                    exif_data[decoded] = str(value)
        return exif_data
    except Exception:
        return {}

VIDEO_EXTS = ('.mp4', '.mov', '.m4v', '.3gp', '.mkv', '.webm', '.avi')

def is_video(path):
    return path.lower().endswith(VIDEO_EXTS)

def video_date_taken(path):
    """Date for a video as 'YYYY:MM:DD HH:MM:SS': from a VID_/PXL_/etc. filename
    like VID_20170401_150634, else the file's modified time."""
    m = re.search(r'(\d{4})(\d{2})(\d{2})[_-]?(\d{2})(\d{2})(\d{2})', os.path.basename(path))
    if m:
        y, mo, d, h, mi, s = map(int, m.groups())
        try:
            datetime(y, mo, d, h, mi, s)
            return f"{y:04d}:{mo:02d}:{d:02d} {h:02d}:{mi:02d}:{s:02d}"
        except ValueError:
            pass
    return datetime.fromtimestamp(os.path.getmtime(path)).strftime("%Y:%m:%d %H:%M:%S")

def video_thumbnail(path):
    """Return a 200px JPEG BytesIO of a video frame via ffmpeg, or None if
    ffmpeg is not installed or fails."""
    if not shutil.which("ffmpeg"):
        return None
    with tempfile.TemporaryDirectory() as tmp:
        out = os.path.join(tmp, "thumb.jpg")
        for seek in ("1", "0"):  # try 1s in, fall back to first frame
            subprocess.run(
                ["ffmpeg", "-y", "-loglevel", "error", "-ss", seek, "-i", path,
                 "-frames:v", "1", "-vf", "scale=200:-2", out],
                stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
            )
            if os.path.exists(out) and os.path.getsize(out) > 0:
                with open(out, "rb") as f:
                    return io.BytesIO(f.read())
    return None

def auto_tags_from_record(data):
    tags = []
    date_str = data.get('date_taken', '')
    if date_str and len(date_str) >= 4 and date_str[:4].isdigit():
        tags.append(date_str[:4])
    camera = data.get('camera', '')
    if camera and camera != 'Unknown':
        tags.append(camera.strip().lower())
    return tags

def upload_image(file_path, quiet=False, force=False):
    filename = os.path.basename(file_path)

    with open(file_path, "rb") as f:
        content_hash = hashlib.md5(f.read()).hexdigest()

    if not force:
        existing = db.collection("images").where("content_hash", "==", content_hash).limit(1).stream()
        if any(True for _ in existing):
            return False  # duplicate

    bucket = storage_client.bucket(BUCKET_NAME)
    video = is_video(file_path)

    # 1. Build thumbnail and metadata first, so a failure leaves nothing in GCS
    thumb_io, thumb_name = None, filename
    if video:
        thumb_io = video_thumbnail(file_path)
        thumb_name = f"{filename}.jpg"
        metadata = {"DateTimeOriginal": video_date_taken(file_path)}
    else:
        img = Image.open(file_path)
        img.thumbnail((200, 200))
        # JPEG doesn't support alpha or palette modes — convert to RGB first
        if img.mode in ("RGBA", "P", "LA"):
            img = img.convert("RGB")
        thumb_io = io.BytesIO()
        img.save(thumb_io, format="JPEG")
        thumb_io.seek(0)
        metadata = get_exif_data(file_path)

    # 2. Upload original and thumbnail
    mime_type = mimetypes.guess_type(file_path)[0] or "application/octet-stream"
    orig_blob = bucket.blob(f"originals/{filename}")
    orig_blob.upload_from_filename(file_path, content_type=mime_type)
    orig_url = f"https://storage.googleapis.com/{BUCKET_NAME}/originals/{filename}"

    thumb_url = None
    if thumb_io is not None:
        thumb_blob = bucket.blob(f"thumbnails/{thumb_name}")
        thumb_blob.upload_from_file(thumb_io, content_type="image/jpeg")
        thumb_url = f"https://storage.googleapis.com/{BUCKET_NAME}/thumbnails/{thumb_name}"

    # 3. Save to Firestore with auto-tags
    record = {
        "name": filename,
        "orig_url": orig_url,
        "thumb_url": thumb_url,
        "camera": metadata.get('Model', 'Unknown'),
        "make": metadata.get('Make', 'Unknown'),
        "date_taken": metadata.get('DateTimeOriginal', 'Unknown'),
        "uploaded_at": firestore.SERVER_TIMESTAMP,
        "content_hash": content_hash,
        "file_size": os.path.getsize(file_path),
        "auto_tagged": True,
    }
    if video:
        record["media_type"] = "video"
        record["mime_type"] = mime_type
    auto_tags = auto_tags_from_record(record)
    if video:
        auto_tags.append("video")
    record["tags"] = auto_tags
    db.collection("images").document(filename).set(record)
    if not quiet:
        print(f"Uploaded: {filename}")
    return True

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--dir", required=True, help="Path to image or directory")
    parser.add_argument(
        "--force",
        action="store_true",
        default=False,
        help="Force upload even if the file already exists in the backup (bypasses duplicate check)",
    )
    args = parser.parse_args()

    target_path = os.path.abspath(args.dir)

    if os.path.isfile(target_path):
        uploaded = upload_image(target_path, force=args.force)
        if not uploaded:
            print("Skipped: duplicate.")
    elif os.path.isdir(target_path):
        files_to_upload = [
            os.path.join(root, f)
            for root, _, files in os.walk(target_path)
            for f in files
            if f.lower().endswith(('jpg', 'jpeg', 'png') + VIDEO_EXTS)
        ]

        if not files_to_upload:
            print("No images or videos found.")
        else:
            if args.force:
                print("⚠️  Force mode enabled — duplicate check bypassed.")
            print(f"🚀 Starting upload of {len(files_to_upload)} files...")
            uploaded, skipped = 0, 0
            for f in tqdm(files_to_upload, desc="Progress", unit="photo"):
                try:
                    if upload_image(f, quiet=True, force=args.force):
                        uploaded += 1
                    else:
                        skipped += 1
                except Exception:
                    print(f"Error uploading {f}")
            print(f"\n✅ {uploaded} uploaded, {skipped} skipped (duplicates).")