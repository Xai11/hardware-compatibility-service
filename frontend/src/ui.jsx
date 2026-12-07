const icons = { success: '✓', warning: '!', error: '!', '': 'i' };

export function Notice({ id, tone = '', role, children }) {
  return <div id={id} role={role} className={['notice', tone].filter(Boolean).join(' ')} hidden={!children}>
    {children && <><span className="notice-icon" aria-hidden="true">{icons[tone]}</span>{children}</>}
  </div>;
}

export function ChoiceOptions({ options, placeholder, optional = false }) {
  return <>
    <option value="" disabled={!optional}>{placeholder}</option>
    {options.map(([id, name]) => <option key={id} value={id}>{name}</option>)}
  </>;
}
