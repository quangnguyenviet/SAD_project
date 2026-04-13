export default function TopHeader() {
  return (
    <header className="flex h-16 items-center justify-between border-b border-gray-800 bg-gray-900/50 px-8 backdrop-blur">
      <div className="flex items-center text-sm text-gray-400">
        <span>Dự án:</span>
        <span className="ml-2 rounded-md border border-gray-700 bg-gray-800 px-3 py-1 font-medium text-white">Project_CCCD_Core</span>
      </div>
      <div className="flex items-center gap-4">
        <span className="relative flex h-3 w-3">
          <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-green-400 opacity-75" />
          <span className="relative inline-flex h-3 w-3 rounded-full bg-green-500" />
        </span>
        <span className="text-sm text-gray-400">GPU Server: Online</span>
      </div>
    </header>
  )
}
