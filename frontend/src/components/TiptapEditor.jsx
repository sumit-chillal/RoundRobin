import React, { useRef, useState } from 'react';
import { useEditor, EditorContent } from '@tiptap/react';
import StarterKit from '@tiptap/starter-kit';
import Link from '@tiptap/extension-link';
import Image from '@tiptap/extension-image';
import {
  Bold,
  Code2,
  Heading2,
  Heading3,
  ImagePlus,
  Italic,
  Link as LinkIcon,
  List,
  ListOrdered,
  Loader2,
  Quote,
  Undo2,
  Redo2,
} from 'lucide-react';
import { toast } from 'sonner';
import { api } from '../api';
import { resolveUploadUrl } from '../utils/badges';

export default function TiptapEditor({ value = '', onChange, placeholder = 'Write rich release notes, embed code blocks or upload images...', minHeight = '220px' }) {
  const fileInputRef = useRef(null);
  const [uploading, setUploading] = useState(false);

  const editor = useEditor({
    extensions: [
      StarterKit.configure({
        heading: { levels: [1, 2, 3] },
      }),
      Link.configure({
        openOnClick: false,
        HTMLAttributes: { class: 'text-teal-600 underline' },
      }),
      Image.configure({
        HTMLAttributes: { class: 'rounded-xl border border-[#E2E8F0] max-w-full my-3' },
      }),
    ],
    content: value,
    editorProps: {
      attributes: {
        class: 'rr-prose focus:outline-none px-4 py-3',
        style: `min-height:${minHeight}`,
        'data-placeholder': placeholder,
      },
    },
    onUpdate: ({ editor: ed }) => {
      onChange?.(ed.getHTML());
    },
  });

  if (!editor) return null;

  const setLink = () => {
    const prev = editor.getAttributes('link').href || '';
    const url = window.prompt('Enter link URL (https://...)', prev);
    if (url === null) return;
    if (url.trim() === '') {
      editor.chain().focus().extendMarkRange('link').unsetLink().run();
      return;
    }
    editor.chain().focus().extendMarkRange('link').setLink({ href: url.trim() }).run();
  };

  const handleImageFile = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setUploading(true);
    try {
      const uploaded = await api.uploadImage(file);
      const absoluteUrl = resolveUploadUrl(uploaded.url);
      editor.chain().focus().setImage({ src: absoluteUrl, alt: file.name }).run();
      toast.success('Image uploaded & inserted');
    } catch (err) {
      toast.error(err.message);
    } finally {
      setUploading(false);
    }
  };

  const toolBtn = (active, onClick, title, children) => (
    <button
      type="button"
      onClick={onClick}
      title={title}
      className={`inline-flex h-8 w-8 items-center justify-center rounded-lg text-xs transition ${
        active
          ? 'bg-[#111827] text-white'
          : 'text-[#475569] hover:bg-slate-100 hover:text-[#0F172A]'
      }`}
    >
      {children}
    </button>
  );

  return (
    <div className="overflow-hidden rounded-2xl border border-[#CBD5E1] bg-white focus-within:border-[#14B8A6] focus-within:ring-2 focus-within:ring-[#14B8A6]/15 transition">
      <div className="flex flex-wrap items-center gap-1 border-b border-[#E2E8F0] bg-[#F8FAFC] px-2.5 py-2">
        {toolBtn(editor.isActive('heading', { level: 2 }), () => editor.chain().focus().toggleHeading({ level: 2 }).run(), 'Heading 2', <Heading2 className="h-4 w-4" />)}
        {toolBtn(editor.isActive('heading', { level: 3 }), () => editor.chain().focus().toggleHeading({ level: 3 }).run(), 'Heading 3', <Heading3 className="h-4 w-4" />)}
        <span className="mx-1 h-5 w-px bg-[#E2E8F0]" />
        {toolBtn(editor.isActive('bold'), () => editor.chain().focus().toggleBold().run(), 'Bold', <Bold className="h-4 w-4" />)}
        {toolBtn(editor.isActive('italic'), () => editor.chain().focus().toggleItalic().run(), 'Italic', <Italic className="h-4 w-4" />)}
        {toolBtn(editor.isActive('codeBlock'), () => editor.chain().focus().toggleCodeBlock().run(), 'Code Block', <Code2 className="h-4 w-4" />)}
        <span className="mx-1 h-5 w-px bg-[#E2E8F0]" />
        {toolBtn(editor.isActive('bulletList'), () => editor.chain().focus().toggleBulletList().run(), 'Bullet List', <List className="h-4 w-4" />)}
        {toolBtn(editor.isActive('orderedList'), () => editor.chain().focus().toggleOrderedList().run(), 'Numbered List', <ListOrdered className="h-4 w-4" />)}
        {toolBtn(editor.isActive('blockquote'), () => editor.chain().focus().toggleBlockquote().run(), 'Quote', <Quote className="h-4 w-4" />)}
        <span className="mx-1 h-5 w-px bg-[#E2E8F0]" />
        {toolBtn(editor.isActive('link'), setLink, 'Insert Link', <LinkIcon className="h-4 w-4" />)}
        <button
          type="button"
          onClick={() => fileInputRef.current?.click()}
          disabled={uploading}
          title="Upload Image (PNG/JPEG/WEBP, max 5MB)"
          className="inline-flex h-8 items-center gap-1 rounded-lg px-2 text-xs font-medium text-[#475569] hover:bg-slate-100 hover:text-[#0F172A] transition disabled:opacity-50"
        >
          {uploading ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <ImagePlus className="h-4 w-4" />}
          <span className="hidden sm:inline">Image</span>
        </button>
        <input ref={fileInputRef} type="file" accept="image/png,image/jpeg,image/webp" className="hidden" onChange={handleImageFile} />
        <div className="ml-auto flex items-center gap-0.5">
          {toolBtn(false, () => editor.chain().focus().undo().run(), 'Undo', <Undo2 className="h-3.5 w-3.5" />)}
          {toolBtn(false, () => editor.chain().focus().redo().run(), 'Redo', <Redo2 className="h-3.5 w-3.5" />)}
        </div>
      </div>
      <EditorContent editor={editor} />
    </div>
  );
}
